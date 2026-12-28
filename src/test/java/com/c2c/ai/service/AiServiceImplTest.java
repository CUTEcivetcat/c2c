package com.c2c.ai.service;

import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.json.JSONUtil;
import com.c2c.ai.client.SpringAiModelClient;
import com.c2c.ai.config.AiRuntimeConfig;
import com.c2c.ai.dto.AiPublishCacheEntry;
import com.c2c.ai.dto.AiPublishRequest;
import com.c2c.ai.dto.AiPublishVO;
import com.c2c.product.entity.Category;
import com.c2c.product.mapper.CategoryMapper;
import com.c2c.system.service.SysConfigService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * AI 发布核心流程单测：
 * 1) 规则模式返回默认描述提示语与可用表单骨架；
 * 2) 缓存命中回放日志使用生成时的预测分类/模型/版本元数据，而非回退后的 categoryId。
 */
class AiServiceImplTest {

    private AiImageService imageService;
    private SpringAiModelClient springAiClient;
    private AiRuntimeConfig aiRuntimeConfig;
    private SysConfigService sysConfigService;
    private CategoryMapper categoryMapper;
    private AiPublishPromptService promptService;
    private AiPublishModelParser modelParser;
    private AiPriceEstimator priceEstimator;
    private AiPublishLogService logService;
    private StringRedisTemplate redisTemplate;
    private ValueOperations<String, String> valueOps;
    private AiServiceImpl service;
    private Category category;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        imageService = mock(AiImageService.class);
        springAiClient = mock(SpringAiModelClient.class);
        aiRuntimeConfig = mock(AiRuntimeConfig.class);
        sysConfigService = mock(SysConfigService.class);
        categoryMapper = mock(CategoryMapper.class);
        promptService = mock(AiPublishPromptService.class);
        modelParser = mock(AiPublishModelParser.class);
        priceEstimator = mock(AiPriceEstimator.class);
        logService = mock(AiPublishLogService.class);
        redisTemplate = mock(StringRedisTemplate.class);
        valueOps = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        service = new AiServiceImpl(imageService, springAiClient, aiRuntimeConfig, sysConfigService,
                categoryMapper, promptService, modelParser, priceEstimator, logService, redisTemplate);

        category = new Category();
        category.setId(101L);
        category.setName("书籍");
        category.setParentId(1L);
        category.setLevel(2);

        when(categoryMapper.selectList(any())).thenReturn(List.of(category));
        when(promptService.legalCategories(anyList())).thenReturn(List.of(category));
        when(promptService.buildSystemPrompt(anyList())).thenReturn("system-prompt");
        when(promptService.version("system-prompt")).thenReturn("pv-current");
        AiImageService.SafeImage img = new AiImageService.SafeImage("/files/a.jpg", new byte[]{1}, "image/jpeg", "img-hash");
        when(imageService.loadImages(eq(1L), anyList())).thenReturn(
                new AiImageService.SafeImageSet(List.of(img), "img-hash"));
        when(imageService.probeImages(eq(1L), anyList())).thenReturn(
                new AiImageService.ImageProbe(List.of("/files/a.jpg"), "meta-hash"));
    }

    private AiPriceEstimator.EstimateResult priceResult() {
        AiPriceEstimator.EstimateResult r = new AiPriceEstimator.EstimateResult();
        r.setPriceMin(new BigDecimal("80.00"));
        r.setPriceSuggest(new BigDecimal("100.00"));
        r.setPriceMax(new BigDecimal("120.00"));
        r.setConfidence(new BigDecimal("0.3000"));
        r.setPriceBasis("规则模式：同品类历史成交均价 ¥100");
        r.setAdviceOnly(false);
        r.setUsedMarketStats(false);
        return r;
    }

    @Test
    void ruleMode_returnsDefaultDescriptionAndSkeleton() {
        when(aiRuntimeConfig.enabled()).thenReturn(false);
        when(priceEstimator.estimate(any())).thenReturn(priceResult());

        AiPublishRequest req = new AiPublishRequest();
        req.setImageUrls(List.of("/files/a.jpg"));
        req.setCategoryId(101L);
        req.setForceRefresh(true);

        AiPublishVO vo = service.intelligentPublish(1L, req);

        assertEquals("rule", vo.getSource());
        assertEquals("ai_disabled", vo.getFallbackReason());
        assertEquals(101L, vo.getCategoryId());
        assertEquals("书籍", vo.getCategoryName());
        assertEquals(2, vo.getCondition());
        assertEquals("", vo.getTitle());
        assertTrue(vo.getDescription().startsWith("【书籍】"));
        assertTrue(vo.getDescription().contains("请补充商品的使用情况"));
        assertEquals(new BigDecimal("100.00"), vo.getPriceSuggest());
        assertNotNull(vo.getNotice());
        assertTrue(vo.getNotice().contains("AI 模型已停用"));

        String expectedConfigVersion = DigestUtil.md5Hex("||pv-current");
        verify(logService).record(eq(1L), anyString(), eq("img-hash"), eq(1), eq(101L),
                isNull(), isNull(), isNull(), eq("pv-current"), eq(expectedConfigVersion),
                eq(vo), eq(false), anyLong());
    }

    @Test
    void cacheHit_usesStoredPredictionMetadataInsteadOfFallbackCategory() {
        AiPublishVO cachedVo = new AiPublishVO();
        cachedVo.setSource("hybrid");
        cachedVo.setCategoryId(101L);          // 回退/最终分类
        cachedVo.setCategoryName("书籍");
        cachedVo.setCondition(3);
        cachedVo.setTitle("缓存标题");
        cachedVo.setDescription("缓存描述");

        AiPublishCacheEntry entry = new AiPublishCacheEntry();
        entry.setResult(cachedVo);
        entry.setPredictedCategoryId(202L);   // 模型实际预测分类，不能被 101 覆盖
        entry.setModel("model-x");
        entry.setPromptVersion("pv-old");
        entry.setConfigVersion("cfg-old");

        String key = service.cacheKey("img-hash", 101L, "pv-current");
        when(valueOps.get(key)).thenReturn(JSONUtil.toJsonStr(entry));

        AiPublishRequest req = new AiPublishRequest();
        req.setImageUrls(List.of("/files/a.jpg"));
        req.setCategoryId(101L);
        req.setForceRefresh(false);

        AiPublishVO vo = service.intelligentPublish(1L, req);

        assertTrue(vo.getCached());
        assertEquals("缓存标题", vo.getTitle());
        verify(logService).record(eq(1L), anyString(), eq("img-hash"), eq(1), eq(101L),
                eq(202L), eq(3), eq("model-x"), eq("pv-old"), eq("cfg-old"),
                eq(vo), eq(true), anyLong());
        verifyNoInteractions(springAiClient, priceEstimator, modelParser);
    }

    @Test
    void metadataFastCacheHit_skipsImageReadAndModelCalls() {
        AiPublishVO cachedVo = new AiPublishVO();
        cachedVo.setSource("hybrid");
        cachedVo.setCategoryId(101L);
        cachedVo.setCategoryName("书籍");
        cachedVo.setCondition(2);
        cachedVo.setTitle("快速缓存标题");

        AiPublishCacheEntry entry = new AiPublishCacheEntry();
        entry.setResult(cachedVo);
        entry.setPredictedCategoryId(101L);
        entry.setModel("model-x");
        entry.setPromptVersion("pv-current");
        entry.setConfigVersion("cfg-current");
        entry.setImageHash("content-hash-from-generation");
        entry.setImageCount(1);

        String fastKey = service.fastCacheKey("meta-hash", 101L, "pv-current");
        when(valueOps.get(fastKey)).thenReturn(JSONUtil.toJsonStr(entry));

        AiPublishRequest req = new AiPublishRequest();
        req.setImageUrls(List.of("/files/a.jpg"));
        req.setCategoryId(101L);
        req.setForceRefresh(false);

        AiPublishVO vo = service.intelligentPublish(1L, req);

        assertTrue(vo.getCached());
        assertEquals("快速缓存标题", vo.getTitle());
        verify(imageService, never()).loadImages(any(), anyList());
        verify(logService).record(eq(1L), anyString(), eq("content-hash-from-generation"), eq(1),
                eq(101L), eq(101L), eq(2), eq("model-x"), eq("pv-current"), eq("cfg-current"),
                eq(vo), eq(true), anyLong());
        verifyNoInteractions(springAiClient, priceEstimator, modelParser);
    }
}
