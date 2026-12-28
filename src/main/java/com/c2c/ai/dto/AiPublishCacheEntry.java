package com.c2c.ai.dto;

import lombok.Data;

/**
 * AI 辅助发布结果缓存包装：除返回给前端的 {@link AiPublishVO} 外，
 * 额外保存生成该结果时的预测分类、模型名与提示词/配置版本，
 * 供缓存命中写日志和评测复现使用（不影响接口出参结构）。
 */
@Data
public class AiPublishCacheEntry {

    /** 缓存的结果本体 */
    private AiPublishVO result;

    /** 模型实际预测分类（未匹配时为 null；缓存命中回放日志时不能用回退后的 categoryId 代替） */
    private Long predictedCategoryId;

    /** 生成该结果的模型名 */
    private String model;

    /** 生成该结果时的提示词版本 */
    private String promptVersion;

    /** 生成该结果时的模型配置版本（Base URL + 模型名 + 提示词版本的安全哈希） */
    private String configVersion;

    /** 图片内容指纹（快速缓存键命中时用于日志，避免重新读取图片计算） */
    private String imageHash;

    /** 参与识别的图片数量 */
    private Integer imageCount;
}
