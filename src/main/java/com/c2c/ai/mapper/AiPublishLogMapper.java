package com.c2c.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.c2c.ai.entity.AiPublishLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.Map;

/**
 * AI 辅助发布日志数据访问层。
 */
@Mapper
public interface AiPublishLogMapper extends BaseMapper<AiPublishLog> {

    /**
     * 管理端评测指标聚合：总量、来源分布、降级率、缓存命中率、平均耗时、采纳率，
     * 以及品类准确率/成色准确率/价格区间命中率（以用户反馈的最终值为准）。
     */
    @Select("SELECT "
            + "COUNT(*) AS total, "
            + "COALESCE(AVG(latency_ms), 0) AS avgLatencyMs, "
            + "COALESCE(SUM(cached = 1), 0) AS cachedCount, "
            + "COALESCE(SUM(fallback_reason IS NOT NULL AND fallback_reason <> ''), 0) AS degradedCount, "
            + "COALESCE(SUM(source = 'model'), 0) AS modelCount, "
            + "COALESCE(SUM(source = 'hybrid'), 0) AS hybridCount, "
            + "COALESCE(SUM(source = 'rule'), 0) AS ruleCount, "
            + "COALESCE(SUM(accepted = 1), 0) AS acceptedCount, "
            + "COALESCE(SUM(predicted_category_id IS NOT NULL AND final_category_id IS NOT NULL), 0) AS catTotal, "
            + "COALESCE(SUM(predicted_category_id IS NOT NULL AND final_category_id IS NOT NULL "
            + "  AND predicted_category_id = final_category_id), 0) AS catHit, "
            + "COALESCE(SUM(predicted_condition IS NOT NULL AND final_condition IS NOT NULL), 0) AS condTotal, "
            + "COALESCE(SUM(predicted_condition IS NOT NULL AND final_condition IS NOT NULL "
            + "  AND predicted_condition = final_condition), 0) AS condHit, "
            + "COALESCE(SUM(final_price IS NOT NULL AND price_min IS NOT NULL AND price_max IS NOT NULL), 0) AS priceTotal, "
            + "COALESCE(SUM(final_price IS NOT NULL AND price_min IS NOT NULL AND price_max IS NOT NULL "
            + "  AND final_price >= price_min AND final_price <= price_max), 0) AS priceHit "
            + "FROM ai_publish_log")
    Map<String, Object> stats();
}
