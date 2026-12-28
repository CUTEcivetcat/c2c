package com.c2c.ai.client;

import cn.hutool.core.util.StrUtil;
import com.c2c.ai.config.AiRuntimeConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.content.Media;
import org.springframework.ai.model.tool.DefaultToolCallingManager;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * Spring AI 模型客户端封装。
 *
 * <p>按 {@link AiRuntimeConfig} 运行时配置（sys_config 热更新）按需构建并缓存
 * {@link OpenAiChatModel}；配置指纹变化时重建。未配置 Base URL / Key 时不构建模型，
 * 上层据此降级本地规则引擎。</p>
 *
 * <p>支持纯文本对话与多模态图片识别；客服工具回调由调用方经 {@link #chatOptions} 注入。</p>
 *
 * @author wzh
 */
@Slf4j
@Component
public class SpringAiModelClient {

    private final AiRuntimeConfig config;

    /** 工具调用循环上限：最多执行 2 轮工具调用，防止小模型重复调用导致请求无限挂起 */
    private static final int MAX_TOOL_ROUNDS = 2;

    private final ToolCallingManager toolCallingManager = DefaultToolCallingManager.builder().build();

    /** 缓存的模型实例与其配置指纹 */
    private volatile OpenAiChatModel cachedModel;
    private volatile String cachedFingerprint;

    public SpringAiModelClient(AiRuntimeConfig config) {
        this.config = config;
    }

    /** 是否已配置可发起真实调用的模型（总开关开启且 Base URL + Key 均非空） */
    public boolean configured() {
        return config.available();
    }

    /**
     * 获取（按需构建/重建）聊天模型；未配置或被管理端停用返回 null。
     */
    public OpenAiChatModel model() {
        if (!config.available()) {
            return null;
        }
        String fingerprint = config.fingerprint();
        OpenAiChatModel local = cachedModel;
        if (local != null && fingerprint.equals(cachedFingerprint)) {
            return local;
        }
        synchronized (this) {
            if (cachedModel != null && fingerprint.equals(cachedFingerprint)) {
                return cachedModel;
            }
            OpenAiApi api = OpenAiApi.builder()
                    .baseUrl(config.baseUrl())
                    .apiKey(config.apiKey())
                    .restClientBuilder(restClientBuilder())
                    .build();
            OpenAiChatOptions defaults = OpenAiChatOptions.builder()
                    .model(config.model())
                    .build();
            // 重试收敛：只尝试 1 次（不重试）。连接/读取失败立刻上抛，
            // 由调用方降级规则引擎并置熔断，避免默认 10 次指数退避把请求拖到分钟级。
            RetryTemplate noRetry = RetryTemplate.builder().maxAttempts(1).build();
            cachedModel = OpenAiChatModel.builder()
                    .openAiApi(api)
                    .defaultOptions(defaults)
                    .retryTemplate(noRetry)
                    .build();
            cachedFingerprint = fingerprint;
            log.info("Spring AI 模型客户端已构建：model={}, baseUrl={}", config.model(), config.baseUrl());
            return cachedModel;
        }
    }

    /** 按配置超时构造 RestClient.Builder */
    private RestClient.Builder restClientBuilder() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        int timeout = (int) Math.max(config.timeout(), 1000L);
        factory.setConnectTimeout(timeout);
        factory.setReadTimeout(timeout);
        return RestClient.builder().requestFactory(factory);
    }

    /** 构造对话选项（温度/最大 token/工具回调/工具上下文） */
    public OpenAiChatOptions chatOptions(double temperature, int maxTokens,
                                         List<ToolCallback> callbacks, Map<String, Object> toolContext) {
        OpenAiChatOptions.Builder builder = OpenAiChatOptions.builder()
                .model(config.model())
                .temperature(temperature)
                .maxTokens(maxTokens);
        if (callbacks != null && !callbacks.isEmpty()) {
            builder.toolCallbacks(callbacks);
            // 关闭 Spring AI 内置的无上限递归工具循环，改为本类 chatText 中有界手动循环
            builder.internalToolExecutionEnabled(false);
        }
        if (toolContext != null && !toolContext.isEmpty()) {
            builder.toolContext(toolContext);
        }
        return builder.build();
    }

    /**
     * 纯文本对话：传入消息列表与选项，返回模型文本；未配置/空回复返回 null。
     *
     * <p>调用失败（超时/连接拒绝/模型错误）时向上抛异常，由调用方统一降级并置熔断，
     * 不在此吞掉异常，避免调用方无法区分"空回复"与"模型不可用"。</p>
     */
    public String chatText(List<Message> messages, OpenAiChatOptions options) {
        OpenAiChatModel model = model();
        if (model == null) {
            return null;
        }
        boolean hasTools = options != null && options.getToolCallbacks() != null && !options.getToolCallbacks().isEmpty();
        if (!hasTools) {
            return extractText(model.call(new Prompt(messages, options)));
        }
        Prompt prompt = new Prompt(messages, options);
        java.util.Set<String> calledSignatures = new java.util.HashSet<>();
        for (int round = 0; round <= MAX_TOOL_ROUNDS; round++) {
            ChatResponse response = model.call(prompt);
            if (response == null || response.getResult() == null) {
                return null;
            }
            if (!response.hasToolCalls()) {
                return extractText(response);
            }
            if (round == MAX_TOOL_ROUNDS) {
                log.warn("AI 工具调用达到上限 {} 轮，降级本地规则兜底", MAX_TOOL_ROUNDS);
                return null;
            }
            String signature = toolCallSignature(response);
            if (!calledSignatures.add(signature)) {
                log.warn("AI 重复调用工具 [{}]，降级本地规则兜底", signature);
                return null;
            }
            ToolExecutionResult result = toolCallingManager.executeToolCalls(prompt, response);
            if (result.returnDirect()) {
                ChatResponse direct = ChatResponse.builder().from(response)
                        .generations(ToolExecutionResult.buildGenerations(result)).build();
                return extractText(direct);
            }
            prompt = new Prompt(result.conversationHistory(), options);
        }
        return null;
    }

    private String extractText(ChatResponse response) {
        if (response == null || response.getResult() == null) {
            return null;
        }
        String text = response.getResult().getOutput().getText();
        return StrUtil.isBlank(text) ? null : text.trim();
    }

    /** 本轮模型请求的全部工具调用（名称+参数）签名，用于识别重复调用 */
    private String toolCallSignature(ChatResponse response) {
        List<org.springframework.ai.chat.messages.AssistantMessage.ToolCall> calls =
                response.getResult().getOutput().getToolCalls();
        if (calls == null || calls.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (org.springframework.ai.chat.messages.AssistantMessage.ToolCall call : calls) {
            if (sb.length() > 0) sb.append('|');
            sb.append(call.name()).append(':').append(call.arguments());
        }
        return sb.toString();
    }

    /**
     * 多模态图片识别（多图）：系统提示词 + 内联图片字节，返回模型原始文本。
     *
     * <p>图片已由上层从受控上传目录安全读取并校验真实 MIME，这里直接以字节构造媒体，
     * 不发起任何远程 URL 拉取（避免 SSRF）。未配置/被停用返回 null；
     * 调用失败（超时/连接拒绝/模型错误）向上抛异常，由调用方统一降级并置熔断。</p>
     */
    public String chatWithImages(String systemPrompt, String userText, List<Media> images,
                                 double temperature, int maxTokens) {
        OpenAiChatModel model = model();
        if (model == null) {
            return null;
        }
        UserMessage.Builder userBuilder = UserMessage.builder().text(userText);
        if (images != null && !images.isEmpty()) {
            userBuilder.media(images);
        }
        Prompt prompt = new Prompt(
                List.of(new SystemMessage(systemPrompt), userBuilder.build()),
                OpenAiChatOptions.builder()
                        .model(config.model())
                        .temperature(temperature)
                        .maxTokens(maxTokens)
                        .build());
        ChatResponse response = model.call(prompt);
        if (response == null || response.getResult() == null) {
            return null;
        }
        String content = response.getResult().getOutput().getText();
        if (StrUtil.isBlank(content)) {
            return null;
        }
        return content.replaceAll("(?s)^```(?:json)?\\s*|\\s*```$", "").trim();
    }
}
