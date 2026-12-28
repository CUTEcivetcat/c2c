package com.c2c.ai.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * AI 辅助发布反馈：上报用户是否采纳/修改 AI 建议，用于评测指标。
 */
@Data
public class AiPublishFeedbackRequest {

    /** 请求追踪 ID（智能发布接口返回的 requestId） */
    private String requestId;

    /** 用户是否采纳 AI 建议 */
    private Boolean accepted;

    /** 用户是否修改过 AI 建议 */
    private Boolean userEdited;

    /** 用户最终提交的分类 ID（可选） */
    private Long finalCategoryId;

    /** 用户最终选择的成色（可选） */
    private Integer finalCondition;

    /** 用户最终填写的售价（可选，用于价格区间命中率统计） */
    private BigDecimal finalPrice;
}
