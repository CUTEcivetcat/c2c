package com.c2c.ai.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.c2c.ai.dto.AiPublishLogVO;
import com.c2c.ai.service.AiPublishLogAdminService;
import com.c2c.common.constant.ApiPath;
import com.c2c.common.result.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 管理端 AI 辅助发布日志与评测指标（需管理员 AI 权限）。
 */
@RestController
@RequiredArgsConstructor
@Tag(name = "AI 发布日志", description = "AI 辅助发布调用日志、评测指标与导出（需管理员权限）")
public class AdminAiPublishController {

    private final AiPublishLogAdminService logAdminService;

    @Operation(summary = "发布日志分页列表", description = "支持时间/用户/来源/是否降级/是否缓存筛选")
    @GetMapping(ApiPath.AI_PUBLISH_ADMIN_LIST)
    public R<Page<AiPublishLogVO>> list(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "开始时间 yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss") @RequestParam(required = false) String startTime,
            @Parameter(description = "结束时间 yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss") @RequestParam(required = false) String endTime,
            @Parameter(description = "用户 ID") @RequestParam(required = false) Long userId,
            @Parameter(description = "来源：model / hybrid / rule") @RequestParam(required = false) String source,
            @Parameter(description = "是否降级") @RequestParam(required = false) Boolean degraded,
            @Parameter(description = "是否缓存命中") @RequestParam(required = false) Boolean cached) {
        return R.ok(logAdminService.listLogs(page, size, startTime, endTime, userId, source, degraded, cached));
    }

    @Operation(summary = "发布评测指标统计",
            description = "品类/成色准确率、价格区间命中率、平均耗时、降级率、缓存命中率、采纳率、熔断状态")
    @GetMapping(ApiPath.AI_PUBLISH_ADMIN_STATS)
    public R<Map<String, Object>> stats() {
        return R.ok(logAdminService.stats());
    }

    @Operation(summary = "发布日志导出数据", description = "按筛选条件返回日志（上限 1000 条），供前端导出 CSV")
    @GetMapping(ApiPath.AI_PUBLISH_ADMIN_EXPORT)
    public R<List<AiPublishLogVO>> export(
            @Parameter(description = "开始时间") @RequestParam(required = false) String startTime,
            @Parameter(description = "结束时间") @RequestParam(required = false) String endTime,
            @Parameter(description = "用户 ID") @RequestParam(required = false) Long userId,
            @Parameter(description = "来源：model / hybrid / rule") @RequestParam(required = false) String source,
            @Parameter(description = "是否降级") @RequestParam(required = false) Boolean degraded,
            @Parameter(description = "是否缓存命中") @RequestParam(required = false) Boolean cached) {
        return R.ok(logAdminService.exportLogs(startTime, endTime, userId, source, degraded, cached));
    }
}
