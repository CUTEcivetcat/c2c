package com.c2c.ai.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.c2c.ai.client.SpringAiModelClient;
import com.c2c.ai.config.AiRuntimeConfig;
import com.c2c.ai.dto.AiPublishCacheEntry;
import com.c2c.ai.dto.AiPublishFeedbackRequest;
import com.c2c.ai.dto.AiPublishRequest;
import com.c2c.ai.dto.AiPublishVO;
import com.c2c.ai.service.AiPublishModelParser.ParsedResult;
import com.c2c.common.exception.BusinessException;
import com.c2c.product.entity.Category;
import com.c2c.product.mapper.CategoryMapper;
import com.c2c.system.constant.SysConfigKey;
import com.c2c.system.service.SysConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.content.Media;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeTypeUtils;

import java.net.SocketTimeoutException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * AI 智能发布核心实现。
 *
 * <p>流程：
 * ① 安全读取图片（归属/路径穿越/真实 MIME/数量体积）并计算多图内容指纹；
 * ② 组装提示词（管理员热更新提示词 + 合法分类列表），缓存键含图片指纹、已选品类、提示词版本；
 * ③ 模型可用时调用多模态模型 → 容错 JSON 解析 → 品类映射；失败/停用/超时/熔断/额度用尽自动降级规则模式；
 * ④ 混合估价（历史成交均价 + 相似商品 + 成色/配件修正 + 模型建议），保证 min ≤ suggest ≤ max；
 * ⑤ 记录调用日志，调用失败不阻断发布主流程。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiServiceImpl implements AiService {

    private static final String CACHE_PREFIX = "ai:publish:v2:";
    private static final String FAST_CACHE_PREFIX = "ai:publish:v2:meta:";
    private static final String QUOTA_PREFIX = "ai:publish:quota:";
    private static final String BREAKER_KEY = "ai:model:breaker";
    private static final long BREAKER_TTL_SECONDS = 60;
    private static final int CACHE_TTL_HOURS = 24;
    private static final int MAX_TITLE_LENGTH = 60;
    private static final int MAX_DESCRIPTION_LENGTH = 1000;
    private static final int DEFAULT_DAILY_LIMIT = 50;

    /** 规则模式（无模型/模型不可用）返回的默认描述提示语 */
    static final String DEFAULT_RULE_DESCRIPTION =
            "请补充商品的使用情况、购买时间、有无明显瑕疵与随附配件等信息；具体成色与功能请以实物为准，请核实。";

    private final AiImageService imageService;
    private final SpringAiModelClient springAiClient;
    private final AiRuntimeConfig aiRuntimeConfig;
    private final SysConfigService sysConfigService;
    private final CategoryMapper categoryMapper;
    private final AiPublishPromptService promptService;
    private final AiPublishModelParser modelParser;
    private final AiPriceEstimator priceEstimator;
    private final AiPublishLogService logService;
    private final StringRedisTemplate redisTemplate;

    @Override
    public AiPublishVO intelligentPublish(Long userId, AiPublishRequest request) {
        long start = System.currentTimeMillis();
        if (userId == null) {
            throw new BusinessException(401, "请先登录");
        }
        if (request == null) {
            throw new BusinessException("请求参数不能为空");
        }
        List<String> urls = request.normalizedImageUrls();
        if (urls.isEmpty()) {
            throw new BusinessException("请先上传商品图片");
        }

        // ① 轻量图片探测（归属/路径/文件元数据，不读取图片内容，用于缓存快速路径）
        AiImageService.ImageProbe probe = imageService.probeImages(userId, urls);

        // ② 分类与提示词
        List<Category> allCategories = loadAllCategories();
        List<Category> legalCategories = promptService.legalCategories(allCategories);
        Category userCategory = findCategory(allCategories, request.getCategoryId());
        Long userCategoryId = userCategory == null ? null : userCategory.getId();
        String systemPrompt = promptService.buildSystemPrompt(allCategories);
        String promptVersion = promptService.version(systemPrompt);
        String configVersion = configVersion(promptVersion);
        String fastKey = fastCacheKey(probe.getMetadataHash(), userCategoryId, promptVersion);
        String requestId = UUID.randomUUID().toString().replace("-", "");
        boolean forceRefresh = Boolean.TRUE.equals(request.getForceRefresh());

        // ③ 快速缓存命中：仅凭文件元数据指纹命中，避免全量读图与内容哈希（不消耗模型额度）
        if (!forceRefresh) {
            AiPublishCacheEntry fastEntry = readCache(fastKey);
            if (fastEntry != null && fastEntry.getResult() != null
                    && StrUtil.isNotBlank(fastEntry.getImageHash())) {
                int cachedCount = fastEntry.getImageCount() != null
                        ? fastEntry.getImageCount() : probe.getImageCount();
                return cachedResponse(userId, requestId, start, userCategoryId,
                        fastEntry, cachedCount, fastEntry.getImageHash());
            }
        }

        // ④ 完整读取校验（真实 MIME、像素尺寸/压缩、内容指纹）
        AiImageService.SafeImageSet imageSet = imageService.loadImages(userId, urls);
        String cacheKey = cacheKey(imageSet.getHash(), userCategoryId, promptVersion);

        // ⑤ 内容指纹缓存命中（缓存键含图片指纹 + 品类 + 提示词版本）
        if (!forceRefresh) {
            AiPublishCacheEntry cachedEntry = readCache(cacheKey);
            if (cachedEntry != null && cachedEntry.getResult() != null) {
                if (StrUtil.isBlank(cachedEntry.getImageHash())) {
                    cachedEntry.setImageHash(imageSet.getHash());
                }
                if (cachedEntry.getImageCount() == null) {
                    cachedEntry.setImageCount(imageSet.getImages().size());
                }
                // 回填元数据快速缓存，后续相同图片可直接走快速命中
                storeCache(fastKey, cachedEntry);
                return cachedResponse(userId, requestId, start, userCategoryId,
                        cachedEntry, imageSet.getImages().size(), imageSet.getHash());
            }
        }

        // ⑥ 模型调用（快速失败，不重试；失败置熔断 60s）
        boolean modelOk = false;
        String fallbackReason = null;
        String modelName = null;
        ParsedResult parsed = null;
        if (!aiRuntimeConfig.enabled()) {
            fallbackReason = "ai_disabled";
        } else if (!aiRuntimeConfig.configured()) {
            fallbackReason = "model_not_configured";
        } else if (breakerOpen()) {
            fallbackReason = "circuit_open";
        } else if (!consumeDailyQuota(userId)) {
            fallbackReason = "daily_limit";
        } else {
            modelName = aiRuntimeConfig.model();
            try {
                List<Media> media = toMedia(imageSet);
                String userText = promptService.buildUserText(imageSet.getImages().size(), userCategory);
                String content = springAiClient.chatWithImages(systemPrompt, userText, media, 0.2, 1000);
                if (StrUtil.isBlank(content)) {
                    fallbackReason = "model_empty";
                } else {
                    parsed = modelParser.parse(content);
                    if (parsed == null || !parsed.hasAnyContent()) {
                        fallbackReason = "parse_error";
                        parsed = null;
                    } else {
                        modelOk = true;
                    }
                }
            } catch (Exception e) {
                setBreaker();
                fallbackReason = isTimeout(e) ? "model_timeout" : "model_error";
                log.warn("AI 发布模型调用失败，降级规则模式: userId={}, reason={}, err={}",
                        userId, fallbackReason, e.getMessage());
            }
        }

        // ⑤ 组织结果
        AiPublishVO vo = new AiPublishVO();
        vo.setRequestId(requestId);
        vo.setCached(false);
        vo.setVisibleFlaws(new ArrayList<>());
        vo.setAccessories(new ArrayList<>());
        Long predictedCategoryId = null;
        StringBuilder notice = new StringBuilder();

        if (modelOk) {
            Category matched = resolveModelCategory(parsed, legalCategories, allCategories);
            predictedCategoryId = matched == null ? null : matched.getId();
            Category finalCategory = matched != null ? matched : userCategory;
            vo.setCategoryId(finalCategory == null ? null : finalCategory.getId());
            vo.setCategoryName(finalCategory == null ? null : finalCategory.getName());
            vo.setItemName(StrUtil.blankToDefault(parsed.getItemName(), null));
            vo.setCondition(parsed.getCondition() != null ? parsed.getCondition() : 2);
            vo.setVisibleFlaws(parsed.getVisibleFlaws() == null ? new ArrayList<>() : parsed.getVisibleFlaws());
            vo.setAccessories(parsed.getAccessories() == null ? new ArrayList<>() : parsed.getAccessories());
            vo.setTitle(buildTitle(parsed, vo.getItemName(), vo.getCondition()));
            vo.setDescription(buildDescription(parsed, vo.getItemName(), vo.getCondition(),
                    vo.getVisibleFlaws(), vo.getAccessories()));
            vo.setFallbackReason(null);
            if (matched == null) {
                if (userCategory != null) {
                    appendNotice(notice, "未能匹配到明确的平台分类，已回退到你选择的分类「" + userCategory.getName() + "」");
                } else if (StrUtil.isNotBlank(parsed.getCategoryName()) || parsed.getCategoryId() != null) {
                    String raw = StrUtil.isNotBlank(parsed.getCategoryName())
                            ? parsed.getCategoryName() : String.valueOf(parsed.getCategoryId());
                    appendNotice(notice, "模型识别的分类「" + raw + "」不在平台分类中，请手动选择商品分类");
                } else {
                    appendNotice(notice, "未能确定商品分类，请手动选择商品分类");
                }
            }
        } else {
            vo.setCategoryId(userCategoryId);
            vo.setCategoryName(userCategory == null ? null : userCategory.getName());
            vo.setCondition(2);
            vo.setItemName(null);
            vo.setTitle("");
            // FR-P08 / 3.3：规则模式仍返回可用的默认描述提示语（默认成色=2，分类与价格见下方）
            String ruleDesc = userCategory == null
                    ? DEFAULT_RULE_DESCRIPTION
                    : "【" + userCategory.getName() + "】" + DEFAULT_RULE_DESCRIPTION;
            vo.setDescription(truncate(ruleDesc, MAX_DESCRIPTION_LENGTH));
            vo.setFallbackReason(fallbackReason);
            String reasonText = fallbackText(fallbackReason);
            if (StrUtil.isNotBlank(reasonText)) {
                appendNotice(notice, reasonText);
            }
            if (userCategory == null) {
                appendNotice(notice, "未选择分类，无法给出历史价格参考，请先选择商品分类");
            }
        }

        // ⑥ 混合价格估算
        AiPriceEstimator.EstimateRequest estReq = new AiPriceEstimator.EstimateRequest();
        estReq.setCategoryId(vo.getCategoryId());
        estReq.setCondition(vo.getCondition());
        estReq.setAccessories(vo.getAccessories());
        estReq.setModelMode(modelOk);
        if (modelOk) {
            estReq.setModelMin(parsed.getPriceMin());
            estReq.setModelMax(parsed.getPriceMax());
            estReq.setModelSuggest(parsed.getPriceSuggest());
            estReq.setModelConfidence(parsed.getConfidence());
            estReq.setModelBasis(parsed.getPriceBasis());
        }
        AiPriceEstimator.EstimateResult est = priceEstimator.estimate(estReq);
        vo.setPriceMin(est.getPriceMin());
        vo.setPriceMax(est.getPriceMax());
        vo.setPriceSuggest(est.getPriceSuggest());
        vo.setConfidence(est.getConfidence());
        vo.setPriceBasis(est.getPriceBasis());
        vo.setAdviceOnly(Boolean.TRUE.equals(est.getAdviceOnly()));
        if (modelOk) {
            vo.setSource(Boolean.TRUE.equals(est.getUsedMarketStats()) ? "hybrid" : "model");
            if (Boolean.TRUE.equals(est.getAdviceOnly())) {
                appendNotice(notice, "同品类成交样本不足，价格区间为参考值，仅供参考，请结合实际定价");
            }
        } else {
            vo.setSource("rule");
            if (est.getPriceSuggest() == null) {
                appendNotice(notice, "暂无历史成交数据可参考，请手动填写售价");
            }
        }
        vo.setNotice(notice.length() == 0 ? null : notice.toString());
        vo.setLatencyMs((int) Math.max(0, System.currentTimeMillis() - start));

        // ⑦ 仅缓存模型结果（规则结果不缓存，避免配置模型后仍返回旧规则结果）
        if (modelOk) {
            writeCache(cacheKey, fastKey, vo, predictedCategoryId, modelName,
                    promptVersion, configVersion, imageSet.getHash(), imageSet.getImages().size());
        }

        // ⑧ 记录日志（失败不影响发布）
        logService.record(userId, requestId, imageSet.getHash(), imageSet.getImages().size(),
                userCategoryId, predictedCategoryId,
                modelOk ? vo.getCondition() : null,
                modelName, promptVersion, configVersion, vo, false, start);
        return vo;
    }

    @Override
    public void submitFeedback(Long userId, AiPublishFeedbackRequest request) {
        if (userId == null) {
            throw new BusinessException(401, "请先登录");
        }
        logService.feedback(userId, request);
    }

    // ==================== 模型/提示词辅助 ====================

    private List<Category> loadAllCategories() {
        try {
            List<Category> list = categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                    .orderByAsc(Category::getLevel).orderByAsc(Category::getSortOrder).orderByAsc(Category::getId));
            return list == null ? new ArrayList<>() : list;
        } catch (Exception e) {
            log.warn("分类列表查询失败: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    private Category findCategory(List<Category> all, Long id) {
        if (id == null || all == null) {
            return null;
        }
        for (Category c : all) {
            if (Objects.equals(c.getId(), id)) {
                return c;
            }
        }
        return null;
    }

    /**
     * 模型分类映射：优先 categoryId（必须是合法分类），其次按 categoryName 精确/包含匹配；
     * 匹配不到返回 null，由上层回退到用户所选分类。
     */
    Category resolveModelCategory(ParsedResult parsed, List<Category> legal, List<Category> all) {
        if (parsed == null) {
            return null;
        }
        Long rawId = parsed.getCategoryId();
        Category byId = findCategory(all, rawId);
        if (byId != null) {
            if (legal.contains(byId)) {
                return byId;
            }
            // 模型返回一级分类时尝试落到其第一个二级子分类
            for (Category c : legal) {
                if (Objects.equals(c.getParentId(), byId.getId())) {
                    return c;
                }
            }
        }
        String name = StrUtil.trim(parsed.getCategoryName());
        if (StrUtil.isBlank(name)) {
            return null;
        }
        Category best = null;
        int bestScore = -1;
        for (Category c : legal) {
            String n = c.getName() == null ? "" : c.getName().trim();
            if (n.isEmpty()) {
                continue;
            }
            int score;
            if (n.equalsIgnoreCase(name)) {
                score = 3;
            } else if (n.contains(name) || name.contains(n)) {
                score = 2;
            } else {
                continue;
            }
            if (c.getLevel() != null && c.getLevel() == 2) {
                score += 1;
            }
            if (score > bestScore) {
                bestScore = score;
                best = c;
            }
        }
        return best;
    }

    private String buildTitle(ParsedResult parsed, String itemName, int condition) {
        if (StrUtil.isNotBlank(parsed.getTitle())) {
            return truncate(parsed.getTitle().trim(), MAX_TITLE_LENGTH);
        }
        if (StrUtil.isNotBlank(itemName)) {
            return truncate(itemName.trim() + " " + conditionText(condition), MAX_TITLE_LENGTH);
        }
        return "";
    }

    private String buildDescription(ParsedResult parsed, String itemName, int condition,
                                    List<String> flaws, List<String> accessories) {
        if (StrUtil.isNotBlank(parsed.getDescription())) {
            return truncate(parsed.getDescription().trim(), MAX_DESCRIPTION_LENGTH);
        }
        List<String> parts = new ArrayList<>();
        if (StrUtil.isNotBlank(itemName)) {
            parts.add(itemName.trim() + "，成色：" + conditionText(condition));
        }
        if (flaws != null && !flaws.isEmpty()) {
            parts.add("可见瑕疵/使用痕迹：" + String.join("、", flaws));
        }
        if (accessories != null && !accessories.isEmpty()) {
            parts.add("附带物品：" + String.join("、", accessories));
        }
        if (parts.isEmpty()) {
            return "";
        }
        return truncate(String.join("。", parts) + "。具体成色与配件请以实物为准，请核实。", MAX_DESCRIPTION_LENGTH);
    }

    private String conditionText(int condition) {
        return switch (condition) {
            case 1 -> "全新";
            case 2 -> "几乎全新";
            case 3 -> "轻微使用";
            case 4 -> "明显使用";
            default -> "几乎全新";
        };
    }

    private List<Media> toMedia(AiImageService.SafeImageSet imageSet) {
        List<Media> media = new ArrayList<>();
        for (AiImageService.SafeImage image : imageSet.getImages()) {
            media.add(Media.builder()
                    .mimeType(MimeTypeUtils.parseMimeType(image.getMimeType()))
                    .data(image.getBytes())
                    .name("image_" + media.size())
                    .build());
        }
        return media;
    }

    // ==================== 缓存 / 限额 / 熔断 ====================

    /** 缓存键：图片内容指纹 + 用户已选分类（未选为 none）+ 提示词版本 */
    String cacheKey(String imageHash, Long categoryId, String promptVersion) {
        return CACHE_PREFIX + imageHash + ":" + (categoryId == null ? "none" : categoryId) + ":" + promptVersion;
    }

    /** 快速缓存键：图片文件元数据指纹 + 用户已选分类 + 提示词版本（命中时无需读取图片内容） */
    String fastCacheKey(String metadataHash, Long categoryId, String promptVersion) {
        return FAST_CACHE_PREFIX + metadataHash + ":" + (categoryId == null ? "none" : categoryId)
                + ":" + promptVersion;
    }

    /** 组装缓存命中响应并写日志（不消耗额度；使用缓存中保存的生成元数据） */
    private AiPublishVO cachedResponse(Long userId, String requestId, long start, Long userCategoryId,
                                       AiPublishCacheEntry cachedEntry, int imageCount, String imageHash) {
        AiPublishVO cached = cachedEntry.getResult();
        cached.setRequestId(requestId);
        cached.setCached(true);
        cached.setLatencyMs((int) Math.max(0, System.currentTimeMillis() - start));
        boolean modelSource = isModelSource(cached.getSource());
        // 缓存回放必须使用生成该结果的元数据，不能用回退后的 categoryId / 当前模型
        Long predictedId = modelSource ? cachedEntry.getPredictedCategoryId() : null;
        Integer predictedCond = modelSource ? cached.getCondition() : null;
        String cachedModel = modelSource ? cachedEntry.getModel() : null;
        logService.record(userId, requestId, imageHash, imageCount, userCategoryId,
                predictedId, predictedCond, cachedModel,
                cachedEntry.getPromptVersion(), cachedEntry.getConfigVersion(),
                cached, true, start);
        return cached;
    }

    /**
     * 模型配置版本：Base URL + 模型名 + 提示词版本的 MD5（不含 API Key），
     * 写入日志与缓存元数据，保证评测结果可复现。
     */
    String configVersion(String promptVersion) {
        String base = StrUtil.nullToEmpty(aiRuntimeConfig.baseUrl());
        String model = StrUtil.nullToEmpty(aiRuntimeConfig.model());
        return DigestUtil.md5Hex(base + "|" + model + "|" + promptVersion);
    }

    private AiPublishCacheEntry readCache(String key) {
        try {
            String cached = redisTemplate.opsForValue().get(key);
            if (StrUtil.isBlank(cached)) {
                return null;
            }
            JSONObject obj = JSONUtil.parseObj(cached);
            AiPublishCacheEntry entry;
            if (obj.containsKey("result")) {
                entry = JSONUtil.toBean(cached, AiPublishCacheEntry.class);
            } else {
                // 兼容升级前只缓存 AiPublishVO 的旧格式（元数据缺失时按 null 处理，避免误记指标）
                entry = new AiPublishCacheEntry();
                entry.setResult(JSONUtil.toBean(cached, AiPublishVO.class));
            }
            AiPublishVO vo = entry.getResult();
            if (vo == null) {
                return null;
            }
            if (vo.getVisibleFlaws() == null) {
                vo.setVisibleFlaws(new ArrayList<>());
            }
            if (vo.getAccessories() == null) {
                vo.setAccessories(new ArrayList<>());
            }
            return entry;
        } catch (Exception e) {
            log.warn("AI 缓存读取失败（忽略，继续走正常流程）: {}", e.getMessage());
            return null;
        }
    }

    private void writeCache(String key, String fastKey, AiPublishVO vo, Long predictedCategoryId,
                            String modelName, String promptVersion, String configVersion,
                            String imageHash, int imageCount) {
        AiPublishCacheEntry entry = new AiPublishCacheEntry();
        entry.setResult(vo);
        entry.setPredictedCategoryId(predictedCategoryId);
        entry.setModel(modelName);
        entry.setPromptVersion(promptVersion);
        entry.setConfigVersion(configVersion);
        entry.setImageHash(imageHash);
        entry.setImageCount(imageCount);
        storeCache(key, entry);
        if (fastKey != null) {
            storeCache(fastKey, entry);
        }
    }

    private void storeCache(String key, AiPublishCacheEntry entry) {
        try {
            int hours = sysConfigService.getInt(SysConfigKey.AI_PUBLISH_CACHE_HOURS, CACHE_TTL_HOURS);
            if (hours <= 0) {
                return;
            }
            hours = Math.min(hours, 168);
            redisTemplate.opsForValue().set(key, JSONUtil.toJsonStr(entry), hours, TimeUnit.HOURS);
        } catch (Exception e) {
            log.warn("AI 结果写缓存失败: {}", e.getMessage());
        }
    }

    /** 每日模型调用额度：仅真正发起模型调用时扣减，缓存命中/规则模式不消耗 */
    private boolean consumeDailyQuota(Long userId) {
        int limit = sysConfigService.getInt(SysConfigKey.AI_PUBLISH_DAILY_LIMIT, DEFAULT_DAILY_LIMIT);
        if (limit <= 0) {
            return true;
        }
        try {
            String key = QUOTA_PREFIX + userId + ":" + LocalDate.now();
            Long count = redisTemplate.opsForValue().increment(key);
            if (count != null && count == 1L) {
                redisTemplate.expire(key, 25, TimeUnit.HOURS);
            }
            return count == null || count <= limit;
        } catch (Exception e) {
            log.warn("AI 发布每日额度校验失败（放行）: {}", e.getMessage());
            return true;
        }
    }

    private boolean breakerOpen() {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(BREAKER_KEY));
        } catch (Exception e) {
            return false;
        }
    }

    private void setBreaker() {
        try {
            redisTemplate.opsForValue().set(BREAKER_KEY, "1", BREAKER_TTL_SECONDS, TimeUnit.SECONDS);
        } catch (Exception ignore) {
            // 熔断标记写入失败不影响本次降级
        }
    }

    private boolean isTimeout(Throwable e) {
        Throwable cur = e;
        while (cur != null) {
            if (cur instanceof SocketTimeoutException || cur instanceof java.net.http.HttpTimeoutException) {
                return true;
            }
            String name = cur.getClass().getSimpleName().toLowerCase();
            String msg = cur.getMessage() == null ? "" : cur.getMessage().toLowerCase();
            if (name.contains("timeout") || msg.contains("timeout") || msg.contains("timed out")) {
                return true;
            }
            cur = cur.getCause();
        }
        return false;
    }

    private boolean isModelSource(String source) {
        return "model".equals(source) || "hybrid".equals(source);
    }

    private String fallbackText(String reason) {
        if (reason == null) {
            return null;
        }
        return switch (reason) {
            case "ai_disabled" -> "AI 模型已停用，当前为规则模式";
            case "model_not_configured" -> "未配置 AI 模型，当前为规则模式";
            case "circuit_open" -> "AI 模型暂时不可用（熔断中），当前为规则模式";
            case "daily_limit" -> "今日 AI 识别额度已用完，当前为规则模式";
            case "model_timeout" -> "AI 模型响应超时，当前为规则模式";
            case "model_error" -> "AI 模型调用失败，当前为规则模式";
            case "model_empty" -> "AI 模型未返回内容，当前为规则模式";
            case "parse_error" -> "AI 模型输出解析失败，当前为规则模式";
            default -> "AI 模型不可用，当前为规则模式";
        };
    }

    private void appendNotice(StringBuilder sb, String text) {
        if (StrUtil.isBlank(text)) {
            return;
        }
        if (sb.length() > 0) {
            sb.append("；");
        }
        sb.append(text);
    }

    private String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }
}
