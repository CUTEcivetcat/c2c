package com.c2c.ai.controller;

import com.c2c.ai.dto.AiPublishFeedbackRequest;
import com.c2c.ai.dto.AiPublishRequest;
import com.c2c.ai.dto.AiPublishVO;
import com.c2c.ai.service.AiService;
import com.c2c.common.constant.ApiPath;
import com.c2c.common.ratelimit.RateLimit;
import com.c2c.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * AI 智能发布（需登录）。
 *
 * <p>多模态识别商品图片（1~6 张）→ 一键回填标题 / 描述 / 分类 / 成色 / 瑕疵 / 配件 + 混合估价；
 * 未配置模型、停用、超时或熔断时自动降级本地规则引擎，功能始终可用且如实标注来源。</p>
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "AI 智能发布", description = "拍照即发布：多图识别 + 自动填写 + 混合估价（需登录）")
public class AiController {

    private final AiService aiService;

    @Operation(summary = "AI 智能填写",
            description = "body：imageUrls（1~6 张已上传图片，兼容旧版 imageUrl）、categoryId（可选）、forceRefresh（可选）；"
                    + "返回标题/描述/分类/成色/瑕疵/配件/价格区间/建议价/置信度/依据/来源/降级原因")
    @RateLimit(limit = 10, windowSec = 60, message = "AI 发布调用过于频繁，请 {minutes} 分钟后重试")
    @PostMapping(ApiPath.AI_INTELLIGENT_PUBLISH)
    public R<AiPublishVO> intelligentPublish(@Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId,
                                             @RequestBody AiPublishRequest request) {
        return R.ok(aiService.intelligentPublish(userId, request));
    }

    @Operation(summary = "AI 发布结果反馈", description = "上报是否采纳/修改及最终分类/成色/价格，用于评测指标")
    @PostMapping(ApiPath.AI_PUBLISH_FEEDBACK)
    public R<Void> feedback(@Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId,
                            @RequestBody AiPublishFeedbackRequest request) {
        aiService.submitFeedback(userId, request);
        return R.ok();
    }
}
