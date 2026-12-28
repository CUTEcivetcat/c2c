package com.c2c.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.c2c.ai.client.SpringAiModelClient;
import com.c2c.ai.dto.AiAssistantStatusVO;
import com.c2c.ai.dto.AiChatRequest;
import com.c2c.ai.dto.AiChatVO;
import com.c2c.ai.entity.Faq;
import com.c2c.common.exception.BusinessException;
import com.c2c.im.entity.Conversation;
import com.c2c.im.entity.Message;
import com.c2c.im.mapper.ConversationMapper;
import com.c2c.im.service.ImService;
import com.c2c.system.constant.SysConfigKey;
import com.c2c.system.service.SysConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * AI 智能客服核心链路（平台助手会话）。
 *
 * <p>流程：开关/限频校验 → 会话归属校验（对端必须是助手账号）→ 落用户消息 →
 * FAQ 检索注入 → 大模型 + Function Calling（最多3轮工具循环）→
 * 失败/未配 Key 走规则引擎（FAQ 直答 / 工具正则直查）→ 助手消息落库（messageType=4，extra 标记来源）。</p>
 *
 * <p>三层降级：大模型+工具 → 规则引擎（FAQ/工具直查）→ 引导语；任何一层异常不影响主流程。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiChatService {

    /** 平台助手账号（user.id 固定，data.sql 种子） */
    public static final long ASSISTANT_ID = 90000001L;

    /** 模型熔断键：调用失败后置 60s，期间直接走规则引擎，避免反复撞不可用模型 */
    private static final String MODEL_BREAKER_KEY = "ai:model:breaker";
    private static final long BREAKER_TTL_SECONDS = 60;

    /** 上下文窗口：只带最近 6 条（3 轮）消息，减少 CPU 模型 prompt 开销 */
    private static final int CHAT_CONTEXT_MESSAGES = 6;

    /** 回复最大 token：系统提示已约束 50 字内，这里兜底防止模型长篇输出拖慢响应 */
    private static final int CHAT_MAX_TOKENS = 250;

    /** 内置默认系统提示词（sys_config 的 ai.system-prompt 留空时回退到此） */
    private static final String DEFAULT_SYSTEM_PROMPT =
            "你是「青禾集市」二手交易平台的官方智能助手。规则：\n"
            + "1. 你只能回答本平台相关问题；回答事实性问题优先使用工具返回的数据，禁止编造。\n"
            + "2. 你只能访问当前登录用户本人的订单/余额数据（工具已做权限收敛）。\n"
            + "3. 以下平台规则可直接引用：\n"
            + "- 下单后30分钟内支付，超时自动取消；已支付订单卖家未发货前可取消并全额退款。\n"
            + "- 支付资金由平台托管，确认收货后打款卖家。\n"
            + "- 商品违规会被下架，可在「我的整改申诉」提交申诉。\n"
            + "4. 用户要求人工/投诉时调用 handoff_to_human 工具。回答控制在150字内，语气友好口语化。";

    private final ImService imService;
    private final ConversationMapper conversationMapper;
    private final SysConfigService sysConfigService;
    private final StringRedisTemplate redisTemplate;
    private final FaqSearchService faqSearchService;
    private final AiChatToolExecutor toolExecutor;
    private final SpringAiModelClient springAiClient;

    /** 单轮问答：校验→落库→模型/规则→回复落库 */
    public AiChatVO chat(Long userId, AiChatRequest req) {
        checkEnabled();
        checkDailyLimit(userId);
        Conversation conv = checkAssistantConversation(req.getConversationId(), userId);

        // 1. 用户消息落库（复用 IM，自动更新会话与未读）
        imService.sendMessage(conv.getId(), userId, ASSISTANT_ID, req.getContent(), 1, null);

        // 2. 生成回复：确定性高频问题直答（在售数量/找商品）→ 模型优先 → 规则兜底
        String reply;
        String source;
        String directReply = null;
        try {
            directReply = toolExecutor.directCountReply(req.getContent(), userId);
            if (directReply == null) {
                directReply = toolExecutor.directProductSearchReply(req.getContent());
            }
        } catch (Exception e) {
            log.warn("AI 确定性直答失败，回退模型/规则: {}", e.getMessage());
        }
        if (directReply != null) {
            reply = directReply;
            source = "rule";
        } else {
            try {
                String modelReply = tryModelReply(conv, userId, req.getContent());
                if (modelReply != null) {
                    reply = modelReply;
                    source = "model";
                } else {
                    reply = ruleReply(userId, req.getContent());
                    source = "rule";
                }
            } catch (Exception e) {
                log.warn("AI 客服生成失败，熔断 {}s 并走规则兜底: {}", BREAKER_TTL_SECONDS, e.getMessage());
                try {
                    redisTemplate.opsForValue().set(MODEL_BREAKER_KEY, "1", BREAKER_TTL_SECONDS, TimeUnit.SECONDS);
                } catch (Exception ignore) {
                    // 熔断标记写入失败不影响本次规则兜底
                }
                reply = ruleReply(userId, req.getContent());
                source = "rule";
            }
        }

        // 3. 助手回复落库（messageType=4 系统灰条；extra 标记 AI 来源）
        Message saved = imService.sendMessage(conv.getId(), ASSISTANT_ID, userId, reply, 4,
                "{\"ai\":true,\"source\":\"" + source + "\"}");
        return AiChatVO.builder()
                .messageId(saved == null ? null : saved.getId())
                .content(reply)
                .source(source)
                .build();
    }

    /** 快捷问题（聊天页 chips） */
    public List<String> faqSuggestions() {
        return faqSearchService.suggestions(8);
    }

    /** 助手状态：是否开启、是否已接入大模型（供前端区分 AI / 规则问答口径） */
    public AiAssistantStatusVO assistantStatus() {
        return AiAssistantStatusVO.builder()
                .enabled(sysConfigService.getBool(SysConfigKey.AI_ASSISTANT_ENABLED, true))
                .modelConfigured(springAiClient.configured())
                .build();
    }

    // ==================== 校验 ====================

    private void checkEnabled() {
        boolean enabled = sysConfigService.getBool(SysConfigKey.AI_ASSISTANT_ENABLED, true);
        if (!enabled) {
            throw new BusinessException("平台助手维护中，请稍后再试");
        }
    }

    private void checkDailyLimit(Long userId) {
        int limit = sysConfigService.getInt(SysConfigKey.AI_ASSISTANT_DAILY_LIMIT, 30);
        // 0 或负数 = 不限次数，直接放行（不计数）
        if (limit <= 0) {
            return;
        }
        String key = "ai:chat:rate:" + userId + ":" + LocalDate.now();
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redisTemplate.expire(key, 25, TimeUnit.HOURS);
        }
        if (count != null && count > limit) {
            throw new BusinessException("今日助手咨询次数已达上限，可前往平台公告查看常见规则");
        }
    }

    private Conversation checkAssistantConversation(Long conversationId, Long userId) {
        Conversation conv = conversationMapper.selectById(conversationId);
        if (conv == null) {
            throw new BusinessException("会话不存在");
        }
        boolean isMember = conv.getUser1Id().equals(userId) || conv.getUser2Id().equals(userId);
        boolean withAssistant = conv.getUser1Id().equals(ASSISTANT_ID) || conv.getUser2Id().equals(ASSISTANT_ID);
        if (!isMember || !withAssistant) {
            throw new BusinessException("该会话不是平台助手会话");
        }
        return conv;
    }

    // ==================== 大模型（Spring AI + 工具回调） ====================

    private String tryModelReply(Conversation conv, Long userId, String userText) {
        if (!springAiClient.configured()) {
            return null; // 未配置 Key → 规则兜底
        }
        if (Boolean.TRUE.equals(redisTemplate.hasKey(MODEL_BREAKER_KEY))) {
            return null; // 熔断期内不再撞模型 → 规则兜底（秒级返回）
        }
        List<Faq> faqHits = faqSearchService.search(userText, 3);
        String configuredPrompt = sysConfigService.get(SysConfigKey.AI_SYSTEM_PROMPT, "");
        String basePrompt = cn.hutool.core.util.StrUtil.isBlank(configuredPrompt)
                ? DEFAULT_SYSTEM_PROMPT : configuredPrompt;
        // 系统提示保持固定内容（不含 FAQ），本地/服务端可复用 KV 前缀缓存，显著降低每次问答的 prompt 耗时
        List<org.springframework.ai.chat.messages.Message> messages = new ArrayList<>();
        messages.add(new SystemMessage(basePrompt));

        // 上下文：本会话最近 6 条（含刚写入的用户消息）
        List<Message> recent = imService.getMessages(conv.getId(), userId, null, null, CHAT_CONTEXT_MESSAGES).getRecords();
        // FAQ 命中内容拼到最后一条用户消息末尾：不改变系统提示前缀，避免破坏前缀缓存
        String faqSuffix = "";
        if (!faqHits.isEmpty()) {
            faqSuffix = "\n\n相关平台规则（可引用，不必逐字重复）：\n"
                    + String.join("\n", faqHits.stream().map(f -> f.getQuestion() + "：" + f.getAnswer()).toList());
        }
        int lastUserIdx = -1;
        for (int i = 0; i < recent.size(); i++) {
            if (recent.get(i).getSenderId().equals(userId)) {
                lastUserIdx = i;
            }
        }
        for (int i = 0; i < recent.size(); i++) {
            Message m = recent.get(i);
            boolean fromUser = m.getSenderId().equals(userId);
            String content = m.getContent() == null ? "" : m.getContent();
            if (fromUser && i == lastUserIdx && !faqSuffix.isEmpty()) {
                content = content + faqSuffix;
            }
            messages.add(fromUser ? new UserMessage(content) : new AssistantMessage(content));
        }

        // 工具回调由框架在模型需要时自动执行循环；userId 闭包传入做权限收敛
        var options = springAiClient.chatOptions(0.3, CHAT_MAX_TOKENS, toolExecutor.callbacks(userId), null);
        return springAiClient.chatText(messages, options);
    }

    // ==================== 规则引擎兜底 ====================

    private String ruleReply(Long userId, String userText) {
        // 1) FAQ 命中直答
        Faq hit = faqSearchService.bestMatch(userText);
        if (hit != null) {
            return hit.getAnswer();
        }
        // 2) 工具正则直查（订单号/余额/公告）
        String direct = toolExecutor.directQueryFromText(userText, userId);
        if (direct != null) {
            return direct;
        }
        // 3) 引导语：未接入大模型（或已被管理端停用）时明确标注本地规则问答，避免与大模型回复口径混淆
        String prefix = springAiClient.configured()
                ? "我还不太理解你的问题～"
                : "当前为本地规则问答，我还不太理解你的问题～";
        return prefix + "可以试试问我：\n· 我的订单到哪了\n· 余额还有多少\n· 搜一下 自行车（找商品）\n· 商品12（查商品详情）\n· 下单后多久付款\n· 如何退款\n也可以点下方常见问题直接查看。";
    }
}
