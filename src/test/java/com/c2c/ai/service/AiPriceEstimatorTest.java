package com.c2c.ai.service;

import com.c2c.ai.mapper.ProductPriceMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 混合估价单测：区间有序性、成色/配件修正、规则模式、样本不足扩区间与仅供参考标记。
 */
class AiPriceEstimatorTest {

    private ProductPriceMapper mapper;
    private AiPriceEstimator estimator;

    @BeforeEach
    void setUp() {
        mapper = mock(ProductPriceMapper.class);
        estimator = new AiPriceEstimator(mapper);
    }

    private Map<String, Object> sold(BigDecimal avg, long cnt) {
        Map<String, Object> m = new HashMap<>();
        m.put("avgPrice", avg);
        m.put("cnt", cnt);
        return m;
    }

    private AiPriceEstimator.EstimateRequest req(Long catId, int condition, List<String> accessories, boolean model) {
        AiPriceEstimator.EstimateRequest r = new AiPriceEstimator.EstimateRequest();
        r.setCategoryId(catId);
        r.setCondition(condition);
        r.setAccessories(accessories);
        r.setModelMode(model);
        return r;
    }

    @Test
    void modelMode_hybrid_blendsHistorySimilarAndModel() {
        when(mapper.avgPriceByCategory(101L)).thenReturn(sold(new BigDecimal("100"), 10));
        when(mapper.similarPrices(101L, 2)).thenReturn(List.of(
                new BigDecimal("90"), new BigDecimal("100"), new BigDecimal("110")));
        AiPriceEstimator.EstimateRequest r = req(101L, 2, List.of("电池", "充电线"), true);
        r.setModelSuggest(new BigDecimal("120"));
        r.setModelMin(new BigDecimal("100"));
        r.setModelMax(new BigDecimal("140"));
        r.setModelConfidence(new BigDecimal("0.8"));
        r.setModelBasis("成色好，配件齐全");

        AiPriceEstimator.EstimateResult res = estimator.estimate(r);

        assertNotNull(res.getPriceMin());
        assertNotNull(res.getPriceSuggest());
        assertNotNull(res.getPriceMax());
        assertTrue(res.getPriceMin().compareTo(res.getPriceSuggest()) <= 0);
        assertTrue(res.getPriceSuggest().compareTo(res.getPriceMax()) <= 0);
        assertTrue(res.getUsedMarketStats());
        assertFalse(res.getAdviceOnly());
        assertTrue(res.getPriceBasis().contains("历史成交均价"));
        assertTrue(res.getPriceBasis().contains("成色修正"));
        assertTrue(res.getPriceBasis().contains("可见配件"));
        assertTrue(res.getPriceBasis().contains("模型建议"));
    }

    @Test
    void modelMode_insufficientSamples_widensAndAdviceOnly() {
        when(mapper.avgPriceByCategory(101L)).thenReturn(sold(new BigDecimal("100"), 1));
        when(mapper.similarPrices(101L, 3)).thenReturn(List.of());
        AiPriceEstimator.EstimateRequest r = req(101L, 3, List.of(), true);
        r.setModelSuggest(new BigDecimal("100"));
        r.setModelConfidence(new BigDecimal("0.9"));

        AiPriceEstimator.EstimateResult res = estimator.estimate(r);

        assertTrue(res.getAdviceOnly());
        assertTrue(res.getPriceBasis().contains("仅供参考"));
        assertTrue(res.getConfidence().compareTo(new BigDecimal("0.55")) <= 0);
        // ±25% 宽区间
        assertEquals(0, new BigDecimal("75.00").compareTo(res.getPriceMin()));
        assertEquals(0, new BigDecimal("125.00").compareTo(res.getPriceMax()));
    }

    @Test
    void modelMode_withoutMarketData_usesModelOnly() {
        when(mapper.avgPriceByCategory(101L)).thenReturn(null);
        when(mapper.similarPrices(any(), anyInt())).thenReturn(List.of());
        AiPriceEstimator.EstimateRequest r = req(101L, 2, List.of(), true);
        r.setModelSuggest(new BigDecimal("88"));
        r.setModelConfidence(new BigDecimal("0.7"));

        AiPriceEstimator.EstimateResult res = estimator.estimate(r);

        assertEquals(0, new BigDecimal("88.00").compareTo(res.getPriceSuggest()));
        assertFalse(res.getUsedMarketStats());
        assertTrue(res.getAdviceOnly());
        assertTrue(res.getPriceMin().compareTo(res.getPriceMax()) < 0);
    }

    @Test
    void modelMode_conditionAffectsPrice() {
        when(mapper.avgPriceByCategory(101L)).thenReturn(sold(new BigDecimal("100"), 10));
        when(mapper.similarPrices(any(), anyInt())).thenReturn(List.of(new BigDecimal("100"), new BigDecimal("100")));

        AiPriceEstimator.EstimateRequest newReq = req(101L, 1, List.of(), true);
        newReq.setModelSuggest(new BigDecimal("100"));
        AiPriceEstimator.EstimateResult newRes = estimator.estimate(newReq);

        AiPriceEstimator.EstimateRequest usedReq = req(101L, 4, List.of(), true);
        usedReq.setModelSuggest(new BigDecimal("100"));
        AiPriceEstimator.EstimateResult usedRes = estimator.estimate(usedReq);

        assertTrue(newRes.getPriceSuggest().compareTo(usedRes.getPriceSuggest()) > 0);
    }

    @Test
    void ruleMode_returnsRangeAroundHistoryAvg() {
        when(mapper.avgPriceByCategory(101L)).thenReturn(sold(new BigDecimal("200"), 4));
        when(mapper.similarPrices(any(), anyInt())).thenReturn(List.of());

        AiPriceEstimator.EstimateResult res = estimator.estimate(req(101L, 2, List.of(), false));

        assertEquals(0, new BigDecimal("200.00").compareTo(res.getPriceSuggest()));
        assertEquals(0, new BigDecimal("160.00").compareTo(res.getPriceMin()));
        assertEquals(0, new BigDecimal("240.00").compareTo(res.getPriceMax()));
        assertFalse(res.getAdviceOnly());
        assertFalse(res.getUsedMarketStats());
        assertTrue(res.getPriceBasis().contains("规则模式"));
    }

    @Test
    void ruleMode_noHistory_returnsNullPricesAdviceOnly() {
        when(mapper.avgPriceByCategory(101L)).thenReturn(null);
        when(mapper.similarPrices(any(), anyInt())).thenReturn(List.of());

        AiPriceEstimator.EstimateResult res = estimator.estimate(req(101L, 2, List.of(), false));

        assertNull(res.getPriceSuggest());
        assertTrue(res.getAdviceOnly());
        assertTrue(res.getPriceBasis().contains("暂无"));
    }
}
