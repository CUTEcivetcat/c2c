package com.c2c.ai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * AI 辅助发布调用日志（ai_publish_log）。
 *
 * <p>记录每次智能发布的图片指纹、品类、来源、模型、价格区间、耗时、缓存/降级原因与用户反馈；
 * 不存储原图、API Key 或完整手机号等敏感信息。</p>
 */
@Data
@TableName("ai_publish_log")
public class AiPublishLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 调用用户 ID */
    private Long userId;

    /** 请求追踪 ID */
    private String requestId;

    /** 图片内容指纹（多图按顺序拼接后再哈希） */
    private String imageHash;

    /** 图片数量 */
    private Integer imageCount;

    /** 用户选择品类（可空） */
    private Long categoryId;

    /** 模型预测品类（可空） */
    private Long predictedCategoryId;

    /** 模型预测成色（可空） */
    private Integer predictedCondition;

    /** 来源：model / hybrid / rule */
    private String source;

    /** 模型名 */
    private String model;

    /** 生成该结果时的提示词版本 */
    private String promptVersion;

    /** 生成该结果时的模型配置版本（Base URL + 模型名 + 提示词版本的安全哈希） */
    private String configVersion;

    private BigDecimal priceMin;

    private BigDecimal priceMax;

    private BigDecimal priceSuggest;

    /** 置信度 0~1 */
    private BigDecimal confidence;

    /** 端到端耗时（毫秒） */
    private Integer latencyMs;

    /** 是否缓存命中 */
    private Integer cached;

    /** 降级原因代码 */
    private String fallbackReason;

    /** 返回结果摘要（脱敏，不含原图与密钥） */
    private String resultJson;

    /** 用户是否采用（反馈后回填） */
    private Integer accepted;

    /** 用户是否修改（反馈后回填） */
    private Integer userEdited;

    /** 用户最终分类（反馈回填） */
    private Long finalCategoryId;

    /** 用户最终成色（反馈回填） */
    private Integer finalCondition;

    /** 用户最终售价（反馈回填） */
    private BigDecimal finalPrice;

    private LocalDateTime createdAt;
}
