package com.c2c.ai.dto;

import cn.hutool.core.util.StrUtil;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * AI 智能发布请求：支持多图（1~6 张）与旧版单图入参。
 */
@Data
public class AiPublishRequest {

    /** 旧版单图 URL（兼容旧前端；imageUrls 为空时使用） */
    private String imageUrl;

    /** 多图 URL 列表（1~6 张，均为当前用户已上传的受控图片地址） */
    private List<String> imageUrls;

    /** 用户已选分类 ID（可选；模型无法判断分类时回退到该分类） */
    private Long categoryId;

    /** 是否跳过缓存强制重新识别（受频控与每日额度约束） */
    private Boolean forceRefresh;

    /**
     * 归一化后的图片地址列表：优先 imageUrls，为空时回退旧版 imageUrl。
     */
    public List<String> normalizedImageUrls() {
        List<String> result = new ArrayList<>();
        if (imageUrls != null) {
            for (String u : imageUrls) {
                if (StrUtil.isNotBlank(u)) {
                    result.add(u.trim());
                }
            }
        }
        if (result.isEmpty() && StrUtil.isNotBlank(imageUrl)) {
            result.add(imageUrl.trim());
        }
        return result;
    }
}
