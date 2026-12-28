package com.c2c.ai.service;

import com.c2c.ai.dto.AiPublishFeedbackRequest;
import com.c2c.ai.dto.AiPublishRequest;
import com.c2c.ai.dto.AiPublishVO;

/**
 * AI 智能发布：多图安全读取 → 多模态结构化识别 → 合法分类映射 → 混合价格估算 → 降级/缓存/日志。
 */
public interface AiService {

    /**
     * 智能填写：模型可用时多模态识别 + 混合估价；未配置/停用/超时/熔断/解析失败自动降级规则模式。
     */
    AiPublishVO intelligentPublish(Long userId, AiPublishRequest request);

    /**
     * 上报用户是否采纳/修改及最终填写值，用于评测指标。
     */
    void submitFeedback(Long userId, AiPublishFeedbackRequest request);
}
