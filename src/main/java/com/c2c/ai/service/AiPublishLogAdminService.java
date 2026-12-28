package com.c2c.ai.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.c2c.ai.client.SpringAiModelClient;
import com.c2c.ai.config.AiRuntimeConfig;
import com.c2c.ai.dto.AiPublishLogVO;
import com.c2c.ai.entity.AiPublishLog;
import com.c2c.ai.mapper.AiPublishLogMapper;
import com.c2c.common.utils.PageUtil;
import com.c2c.product.entity.Category;
import com.c2c.product.mapper.CategoryMapper;
import com.c2c.user.entity.User;
import com.c2c.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 管理端 AI 辅助发布日志查询、指标统计与导出。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiPublishLogAdminService {

    /** 单次导出行数上限 */
    public static final int EXPORT_LIMIT = 1000;

    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final String BREAKER_KEY = "ai:model:breaker";

    private final AiPublishLogMapper logMapper;
    private final UserMapper userMapper;
    private final CategoryMapper categoryMapper;
    private final AiRuntimeConfig aiRuntimeConfig;
    private final SpringAiModelClient springAiModelClient;
    private final StringRedisTemplate redisTemplate;

    /** 分页查询日志 */
    public Page<AiPublishLogVO> listLogs(int page, int size, String startTime, String endTime,
                                         Long userId, String source, Boolean degraded, Boolean cached) {
        int p = PageUtil.normalizePage(page);
        int s = PageUtil.normalizeSize(size);
        Page<AiPublishLog> raw = logMapper.selectPage(new Page<>(p, s),
                buildWrapper(startTime, endTime, userId, source, degraded, cached));
        Page<AiPublishLogVO> result = new Page<>(raw.getCurrent(), raw.getSize(), raw.getTotal());
        result.setRecords(assemble(raw.getRecords()));
        return result;
    }

    /** 导出数据（上限 {@link #EXPORT_LIMIT} 条，供前端生成 CSV） */
    public List<AiPublishLogVO> exportLogs(String startTime, String endTime, Long userId,
                                           String source, Boolean degraded, Boolean cached) {
        List<AiPublishLog> rows = logMapper.selectList(
                buildWrapper(startTime, endTime, userId, source, degraded, cached)
                        .last("LIMIT " + EXPORT_LIMIT));
        return assemble(rows);
    }

    /**
     * 评测指标与监控：来源分布、降级率、缓存命中率、平均耗时、采纳率、
     * 品类/成色准确率、价格区间命中率、熔断状态与模型配置状态。
     */
    public Map<String, Object> stats() {
        Map<String, Object> raw = logMapper.stats();
        long total = num(raw == null ? null : raw.get("total"));
        long avgLatency = Math.round(numD(raw == null ? null : raw.get("avgLatencyMs")));
        long cached = num(raw == null ? null : raw.get("cachedCount"));
        long degraded = num(raw == null ? null : raw.get("degradedCount"));
        long model = num(raw == null ? null : raw.get("modelCount"));
        long hybrid = num(raw == null ? null : raw.get("hybridCount"));
        long rule = num(raw == null ? null : raw.get("ruleCount"));
        long accepted = num(raw == null ? null : raw.get("acceptedCount"));
        long catTotal = num(raw == null ? null : raw.get("catTotal"));
        long catHit = num(raw == null ? null : raw.get("catHit"));
        long condTotal = num(raw == null ? null : raw.get("condTotal"));
        long condHit = num(raw == null ? null : raw.get("condHit"));
        long priceTotal = num(raw == null ? null : raw.get("priceTotal"));
        long priceHit = num(raw == null ? null : raw.get("priceHit"));

        Map<String, Object> result = new HashMap<>();
        result.put("total", total);
        result.put("modelCount", model);
        result.put("hybridCount", hybrid);
        result.put("ruleCount", rule);
        result.put("avgLatencyMs", avgLatency);
        result.put("cachedCount", cached);
        result.put("cacheHitRate", rate(cached, total));
        result.put("degradedCount", degraded);
        result.put("degradedRate", rate(degraded, total));
        result.put("modelSuccessRate", rate(model + hybrid, total));
        result.put("acceptedCount", accepted);
        result.put("acceptRate", rate(accepted, total));
        result.put("catTotal", catTotal);
        result.put("categoryAccuracy", rate(catHit, catTotal));
        result.put("condTotal", condTotal);
        result.put("conditionAccuracy", rate(condHit, condTotal));
        result.put("priceTotal", priceTotal);
        result.put("priceHitRate", rate(priceHit, priceTotal));
        result.put("aiEnabled", aiRuntimeConfig.enabled());
        result.put("modelConfigured", springAiModelClient.configured());
        result.put("breakerOpen", breakerOpen());
        return result;
    }

    // ==================== 内部方法 ====================

    private LambdaQueryWrapper<AiPublishLog> buildWrapper(String startTime, String endTime, Long userId,
                                                          String source, Boolean degraded, Boolean cached) {
        LambdaQueryWrapper<AiPublishLog> w = new LambdaQueryWrapper<>();
        LocalDateTime start = parseTime(startTime, false);
        LocalDateTime end = parseTime(endTime, true);
        if (start != null) {
            w.ge(AiPublishLog::getCreatedAt, start);
        }
        if (end != null) {
            w.le(AiPublishLog::getCreatedAt, end);
        }
        if (userId != null) {
            w.eq(AiPublishLog::getUserId, userId);
        }
        if (StrUtil.isNotBlank(source)) {
            w.eq(AiPublishLog::getSource, source.trim());
        }
        if (Boolean.TRUE.equals(degraded)) {
            w.isNotNull(AiPublishLog::getFallbackReason).ne(AiPublishLog::getFallbackReason, "");
        } else if (Boolean.FALSE.equals(degraded)) {
            w.and(q -> q.isNull(AiPublishLog::getFallbackReason).or().eq(AiPublishLog::getFallbackReason, ""));
        }
        if (Boolean.TRUE.equals(cached)) {
            w.eq(AiPublishLog::getCached, 1);
        } else if (Boolean.FALSE.equals(cached)) {
            w.eq(AiPublishLog::getCached, 0);
        }
        w.orderByDesc(AiPublishLog::getCreatedAt).orderByDesc(AiPublishLog::getId);
        return w;
    }

    private List<AiPublishLogVO> assemble(List<AiPublishLog> rows) {
        List<AiPublishLogVO> list = new ArrayList<>();
        if (rows == null || rows.isEmpty()) {
            return list;
        }
        Set<Long> userIds = rows.stream().map(AiPublishLog::getUserId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<Long, User> userMap = userIds.isEmpty() ? new HashMap<>()
                : userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u, (a, b) -> a));
        Set<Long> categoryIds = rows.stream()
                .flatMap(r -> java.util.stream.Stream.of(r.getCategoryId(), r.getPredictedCategoryId(), r.getFinalCategoryId()))
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> catMap = new HashMap<>();
        if (!categoryIds.isEmpty()) {
            try {
                for (Category c : categoryMapper.selectBatchIds(categoryIds)) {
                    catMap.put(c.getId(), c.getName());
                }
            } catch (Exception e) {
                log.warn("填充分类名称失败: {}", e.getMessage());
            }
        }
        for (AiPublishLog r : rows) {
            AiPublishLogVO vo = new AiPublishLogVO();
            vo.setId(r.getId());
            vo.setUserId(r.getUserId());
            User u = userMap.get(r.getUserId());
            vo.setUserNickname(u != null && StrUtil.isNotBlank(u.getNickname())
                    ? u.getNickname() : "用户" + r.getUserId());
            vo.setRequestId(r.getRequestId());
            vo.setImageHash(r.getImageHash());
            vo.setImageCount(r.getImageCount());
            vo.setCategoryId(r.getCategoryId());
            vo.setCategoryName(catMap.get(r.getCategoryId()));
            vo.setPredictedCategoryId(r.getPredictedCategoryId());
            vo.setPredictedCategoryName(catMap.get(r.getPredictedCategoryId()));
            vo.setPredictedCondition(r.getPredictedCondition());
            vo.setSource(r.getSource());
            vo.setModel(r.getModel());
            vo.setPromptVersion(r.getPromptVersion());
            vo.setConfigVersion(r.getConfigVersion());
            vo.setPriceMin(r.getPriceMin());
            vo.setPriceMax(r.getPriceMax());
            vo.setPriceSuggest(r.getPriceSuggest());
            vo.setConfidence(r.getConfidence());
            vo.setLatencyMs(r.getLatencyMs());
            vo.setCached(r.getCached() != null && r.getCached() == 1);
            vo.setFallbackReason(r.getFallbackReason());
            vo.setAccepted(r.getAccepted() == null ? null : r.getAccepted() == 1);
            vo.setUserEdited(r.getUserEdited() == null ? null : r.getUserEdited() == 1);
            vo.setFinalCategoryId(r.getFinalCategoryId());
            vo.setFinalCategoryName(catMap.get(r.getFinalCategoryId()));
            vo.setFinalCondition(r.getFinalCondition());
            vo.setFinalPrice(r.getFinalPrice());
            vo.setCreatedAt(r.getCreatedAt());
            list.add(vo);
        }
        return list;
    }

    /** 时间筛选：支持 yyyy-MM-dd（按整天边界）与 yyyy-MM-dd HH:mm:ss */
    LocalDateTime parseTime(String text, boolean endOfDay) {
        if (StrUtil.isBlank(text)) {
            return null;
        }
        String t = text.trim();
        try {
            if (t.length() == 10) {
                LocalDate d = LocalDate.parse(t, DATE_FMT);
                return endOfDay ? LocalDateTime.of(d, LocalTime.of(23, 59, 59)) : d.atStartOfDay();
            }
            return LocalDateTime.parse(t, DATETIME_FMT);
        } catch (Exception e) {
            throw new com.c2c.common.exception.BusinessException("时间格式非法：" + t + "（应为 yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss）");
        }
    }

    private boolean breakerOpen() {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(BREAKER_KEY));
        } catch (Exception e) {
            return false;
        }
    }

    /** 比率（保留 4 位小数，0~1）；分母为 0 返回 0 */
    private BigDecimal rate(long numerator, long denominator) {
        if (denominator <= 0) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(numerator).divide(new BigDecimal(denominator), 4, RoundingMode.HALF_UP);
    }

    private long num(Object v) {
        if (v == null) return 0;
        if (v instanceof Number n) return n.longValue();
        try {
            return new BigDecimal(String.valueOf(v)).longValue();
        } catch (Exception e) {
            return 0;
        }
    }

    private double numD(Object v) {
        if (v == null) return 0;
        if (v instanceof Number n) return n.doubleValue();
        try {
            return new BigDecimal(String.valueOf(v)).doubleValue();
        } catch (Exception e) {
            return 0;
        }
    }
}
