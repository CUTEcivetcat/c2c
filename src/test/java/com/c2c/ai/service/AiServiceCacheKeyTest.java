package com.c2c.ai.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

/**
 * 缓存键组成单测：必须包含图片指纹、用户所选品类与提示词版本。
 */
class AiServiceCacheKeyTest {

    private AiServiceImpl newService() {
        return new AiServiceImpl(
                mock(AiImageService.class), mock(com.c2c.ai.client.SpringAiModelClient.class),
                mock(com.c2c.ai.config.AiRuntimeConfig.class), mock(com.c2c.system.service.SysConfigService.class),
                mock(com.c2c.product.mapper.CategoryMapper.class), mock(AiPublishPromptService.class),
                mock(AiPublishModelParser.class), mock(AiPriceEstimator.class),
                mock(AiPublishLogService.class), mock(org.springframework.data.redis.core.StringRedisTemplate.class));
    }

    @Test
    void cacheKey_includesImageHashCategoryAndPromptVersion() {
        AiServiceImpl service = newService();
        String k1 = service.cacheKey("hashA", 101L, "ver1");
        assertNotEquals(k1, service.cacheKey("hashB", 101L, "ver1"));
        assertNotEquals(k1, service.cacheKey("hashA", null, "ver1"));
        assertNotEquals(k1, service.cacheKey("hashA", 102L, "ver1"));
        assertNotEquals(k1, service.cacheKey("hashA", 101L, "ver2"));
        assertTrue(k1.contains("hashA"));
        assertTrue(k1.contains("101"));
        assertTrue(k1.contains("ver1"));
    }

    @Test
    void fastCacheKey_includesMetadataHashCategoryAndPromptVersion() {
        AiServiceImpl service = newService();
        String k1 = service.fastCacheKey("metaA", 101L, "ver1");
        assertNotEquals(k1, service.fastCacheKey("metaB", 101L, "ver1"));
        assertNotEquals(k1, service.fastCacheKey("metaA", null, "ver1"));
        assertNotEquals(k1, service.fastCacheKey("metaA", 102L, "ver1"));
        assertNotEquals(k1, service.fastCacheKey("metaA", 101L, "ver2"));
        assertTrue(k1.contains("meta"));
    }
}
