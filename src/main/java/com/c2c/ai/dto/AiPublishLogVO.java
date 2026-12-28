package com.c2c.ai.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 管理端 AI 辅助发布日志视图。
 */
@Data
public class AiPublishLogVO {

    private Long id;
    private Long userId;
    private String userNickname;
    private String requestId;
    private String imageHash;
    private Integer imageCount;
    private Long categoryId;
    private String categoryName;
    private Long predictedCategoryId;
    private String predictedCategoryName;
    private Integer predictedCondition;
    private String source;
    private String model;
    private String promptVersion;
    private String configVersion;
    private BigDecimal priceMin;
    private BigDecimal priceMax;
    private BigDecimal priceSuggest;
    private BigDecimal confidence;
    private Integer latencyMs;
    private Boolean cached;
    private String fallbackReason;
    private Boolean accepted;
    private Boolean userEdited;
    private Long finalCategoryId;
    private String finalCategoryName;
    private Integer finalCondition;
    private BigDecimal finalPrice;
    private LocalDateTime createdAt;
}
