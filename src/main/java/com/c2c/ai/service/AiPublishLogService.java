package com.c2c.ai.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.c2c.ai.dto.AiPublishFeedbackRequest;
import com.c2c.ai.dto.AiPublishVO;
import com.c2c.ai.entity.AiPublishLog;
import com.c2c.ai.mapper.AiPublishLogMapper;
import com.c2c.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * AI 辅助发布日志与反馈服务。
 *
 * <p>日志写入失败不影响发布主流程（降级为仅记录应用日志）；
 * 反馈按 requestId + userId 回填是否采纳/修改与最终分类/成色/价格，供管理端评测指标使用。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiPublishLogService {

    private final AiPublishLogMapper logMapper;

    /**
     * 记录一次 AI 辅助发布调用（异常时吞掉，不阻断发布）。
     */
    public void record(Long userId, String requestId, String imageHash, int imageCount,
                       Long categoryId, Long predictedCategoryId, Integer predictedCondition,
                       String modelName, String promptVersion, String configVersion,
                       AiPublishVO vo, boolean cached, long startMillis) {
        try {
            AiPublishLog logRow = new AiPublishLog();
            logRow.setUserId(userId);
            logRow.setRequestId(requestId);
            logRow.setImageHash(imageHash);
            logRow.setImageCount(imageCount);
            logRow.setCategoryId(categoryId);
            logRow.setPredictedCategoryId(predictedCategoryId);
            logRow.setPredictedCondition(predictedCondition);
            logRow.setSource(vo.getSource());
            logRow.setModel(StrUtil.blankToDefault(modelName, null));
            logRow.setPromptVersion(StrUtil.blankToDefault(promptVersion, null));
            logRow.setConfigVersion(StrUtil.blankToDefault(configVersion, null));
            logRow.setPriceMin(vo.getPriceMin());
            logRow.setPriceMax(vo.getPriceMax());
            logRow.setPriceSuggest(vo.getPriceSuggest());
            logRow.setConfidence(vo.getConfidence());
            logRow.setLatencyMs((int) Math.max(0, System.currentTimeMillis() - startMillis));
            logRow.setCached(cached ? 1 : 0);
            logRow.setFallbackReason(StrUtil.blankToDefault(vo.getFallbackReason(), null));
            logRow.setResultJson(JSONUtil.toJsonStr(vo));
            logRow.setCreatedAt(LocalDateTime.now());
            logMapper.insert(logRow);
        } catch (Exception e) {
            log.warn("AI 发布日志写入失败（忽略，不影响发布）: requestId={}, err={}", requestId, e.getMessage());
        }
    }

    /**
     * 用户反馈：是否采纳/修改与最终填写值。
     */
    public void feedback(Long userId, AiPublishFeedbackRequest req) {
        if (req == null || StrUtil.isBlank(req.getRequestId())) {
            throw new BusinessException("requestId 不能为空");
        }
        AiPublishLog row = logMapper.selectOne(new LambdaQueryWrapper<AiPublishLog>()
                .eq(AiPublishLog::getRequestId, req.getRequestId().trim())
                .eq(AiPublishLog::getUserId, userId)
                .last("LIMIT 1"));
        if (row == null) {
            throw new BusinessException("AI 调用记录不存在或已过期");
        }
        if (req.getAccepted() != null) {
            row.setAccepted(req.getAccepted() ? 1 : 0);
        }
        if (req.getUserEdited() != null) {
            row.setUserEdited(req.getUserEdited() ? 1 : 0);
        }
        if (req.getFinalCategoryId() != null) {
            row.setFinalCategoryId(req.getFinalCategoryId());
        }
        if (req.getFinalCondition() != null) {
            row.setFinalCondition(req.getFinalCondition());
        }
        if (req.getFinalPrice() != null) {
            row.setFinalPrice(req.getFinalPrice());
        }
        logMapper.updateById(row);
    }
}
