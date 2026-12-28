package com.c2c.ai.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * AI 智能发布出参：多模态识别 + 混合价格估算 + 来源/降级说明。
 *
 * <p>{@code source}：{@code model} = 纯模型结果，{@code hybrid} = 模型识别 + 历史成交/相似商品混合估价，
 * {@code rule} = 规则引擎降级结果。</p>
 */
@Data
public class AiPublishVO {

    /** 请求追踪 ID（反馈与日志关联） */
    private String requestId;

    /** 识别到的物品主体名称 */
    private String itemName;

    /** 建议标题 */
    private String title;

    /** 建议描述 */
    private String description;

    /** 最终建议分类 ID（模型映射失败时回退到用户所选分类） */
    private Long categoryId;

    /** 分类名 */
    private String categoryName;

    /** 成色：1 全新 / 2 几乎全新 / 3 轻微使用 / 4 明显使用 */
    private Integer condition;

    /** 图片可见瑕疵（仅图片可见信息） */
    private List<String> visibleFlaws = new ArrayList<>();

    /** 图片可见配件 */
    private List<String> accessories = new ArrayList<>();

    /** 建议最低价 */
    private BigDecimal priceMin;

    /** 建议最高价 */
    private BigDecimal priceMax;

    /** 建议价（满足 priceMin <= priceSuggest <= priceMax） */
    private BigDecimal priceSuggest;

    /** 置信度 0~1 */
    private BigDecimal confidence;

    /** 估价依据说明 */
    private String priceBasis;

    /** 是否仅为参考（历史样本不足或超出可靠范围） */
    private Boolean adviceOnly;

    /** 结果来源：model / hybrid / rule */
    private String source;

    /** 降级原因代码（模型正常时为空）：model_not_configured / ai_disabled / circuit_open /
     *  daily_limit / model_timeout / model_error / model_empty / parse_error */
    private String fallbackReason;

    /** 面向用户的提示（分类未选择 / 样本不足仅供参考等） */
    private String notice;

    /** 是否命中缓存 */
    private Boolean cached;

    /** 端到端耗时（毫秒） */
    private Integer latencyMs;
}
