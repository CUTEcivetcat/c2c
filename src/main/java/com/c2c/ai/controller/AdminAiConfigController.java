package com.c2c.ai.controller;

import com.c2c.ai.config.AiRuntimeConfig;
import com.c2c.common.constant.ApiPath;
import com.c2c.common.exception.BusinessException;
import com.c2c.common.result.R;
import com.c2c.review.entity.AdminLog;
import com.c2c.review.mapper.AdminLogMapper;
import com.c2c.system.constant.SysConfigKey;
import com.c2c.system.service.SysConfigService;
import com.c2c.user.entity.User;
import com.c2c.user.mapper.UserMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 管理端 AI 配置（模型与提示词，API Key 脱敏）：GET/PUT /admin/ai/config。
 *
 * <p>与通用「系统设置」接口共享 sys_config 热更新存储，保存后无需重启；
 * 支持一键停用/恢复（ai.enabled），停用后保留 Base URL/Key 配置方便随时恢复。</p>
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@Tag(name = "AI 配置", description = "模型接入、提示词、发布限制配置（仅总管理员；API Key 脱敏）")
public class AdminAiConfigController {

    private final SysConfigService sysConfigService;
    private final AiRuntimeConfig aiRuntimeConfig;
    private final UserMapper userMapper;
    private final AdminLogMapper adminLogMapper;

    @Operation(summary = "获取 AI 配置", description = "API Key 脱敏展示（已配置返回 ******，未配置返回空串）")
    @GetMapping(ApiPath.ADMIN_AI_CONFIG)
    public R<Map<String, Object>> getConfig(@Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId) {
        requireTopAdmin(userId);
        return R.ok(buildView());
    }

    @Operation(summary = "更新 AI 配置", description = "仅更新传入字段；API Key 留空或 ****** 视为不修改；保存即热更新")
    @PutMapping(ApiPath.ADMIN_AI_CONFIG)
    public R<Map<String, Object>> updateConfig(@Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId,
                                               @RequestBody Map<String, Object> body) {
        requireTopAdmin(userId);
        if (body == null || body.isEmpty()) {
            throw new BusinessException("配置内容不能为空");
        }
        List<String> changed = new ArrayList<>();

        if (body.containsKey("baseUrl")) {
            updateKey(userId, SysConfigKey.AI_BASE_URL, str(body.get("baseUrl")).trim(), changed, "baseUrl");
        }
        if (body.containsKey("apiKey")) {
            String key = str(body.get("apiKey")).trim();
            // 留空 / 脱敏占位符 = 不修改已有 Key
            if (!key.isEmpty() && !"******".equals(key)) {
                updateKey(userId, SysConfigKey.AI_API_KEY, key, changed, "apiKey");
            }
        }
        if (body.containsKey("model")) {
            String model = str(body.get("model")).trim();
            if (model.isEmpty()) {
                throw new BusinessException("模型名不能为空");
            }
            updateKey(userId, SysConfigKey.AI_MODEL, model, changed, "model");
        }
        if (body.containsKey("timeout")) {
            int timeout = intVal(body.get("timeout"), 15000);
            if (timeout < 1000 || timeout > 120000) {
                throw new BusinessException("超时时间需在 1000~120000 毫秒之间");
            }
            updateKey(userId, SysConfigKey.AI_TIMEOUT, String.valueOf(timeout), changed, "timeout");
        }
        if (body.containsKey("enabled")) {
            boolean enabled = boolVal(body.get("enabled"), true);
            updateKey(userId, SysConfigKey.AI_ENABLED, enabled ? "true" : "false", changed, "enabled");
        }
        if (body.containsKey("systemPrompt")) {
            updateKey(userId, SysConfigKey.AI_SYSTEM_PROMPT, str(body.get("systemPrompt")).trim(), changed, "systemPrompt");
        }
        if (body.containsKey("publishPrompt")) {
            updateKey(userId, SysConfigKey.AI_PUBLISH_PROMPT, str(body.get("publishPrompt")).trim(), changed, "publishPrompt");
        }
        if (body.containsKey("publishDailyLimit")) {
            int limit = intVal(body.get("publishDailyLimit"), 50);
            if (limit < 0) {
                throw new BusinessException("每日调用上限不能为负数");
            }
            updateKey(userId, SysConfigKey.AI_PUBLISH_DAILY_LIMIT, String.valueOf(limit), changed, "publishDailyLimit");
        }
        if (body.containsKey("publishMaxImages")) {
            int maxImages = intVal(body.get("publishMaxImages"), 6);
            if (maxImages < 1 || maxImages > 6) {
                throw new BusinessException("单次图片数量需在 1~6 之间");
            }
            updateKey(userId, SysConfigKey.AI_PUBLISH_MAX_IMAGES, String.valueOf(maxImages), changed, "publishMaxImages");
        }
        if (body.containsKey("publishMaxImageMb")) {
            int maxMb = intVal(body.get("publishMaxImageMb"), 10);
            if (maxMb < 1 || maxMb > 20) {
                throw new BusinessException("单张图片大小需在 1~20MB 之间");
            }
            updateKey(userId, SysConfigKey.AI_PUBLISH_MAX_IMAGE_MB, String.valueOf(maxMb), changed, "publishMaxImageMb");
        }
        if (body.containsKey("publishCacheHours")) {
            int hours = intVal(body.get("publishCacheHours"), 24);
            if (hours < 0 || hours > 168) {
                throw new BusinessException("缓存时长需在 0~168 小时之间");
            }
            updateKey(userId, SysConfigKey.AI_PUBLISH_CACHE_HOURS, String.valueOf(hours), changed, "publishCacheHours");
        }
        if (body.containsKey("publishMaxImagePixels")) {
            int pixels = intVal(body.get("publishMaxImagePixels"), 25_000_000);
            if (pixels < 1 || pixels > 100_000_000) {
                throw new BusinessException("图片最大像素数需在 1~100000000 之间");
            }
            updateKey(userId, SysConfigKey.AI_PUBLISH_MAX_IMAGE_PIXELS, String.valueOf(pixels),
                    changed, "publishMaxImagePixels");
        }
        if (body.containsKey("publishMaxImageEdge")) {
            int edge = intVal(body.get("publishMaxImageEdge"), 2048);
            if (edge < 0 || edge > 8192) {
                throw new BusinessException("图片长边压缩上限需在 0~8192 像素之间（0=不压缩）");
            }
            updateKey(userId, SysConfigKey.AI_PUBLISH_MAX_IMAGE_EDGE, String.valueOf(edge),
                    changed, "publishMaxImageEdge");
        }

        if (!changed.isEmpty()) {
            AdminLog adminLog = new AdminLog();
            adminLog.setOperatorId(userId);
            adminLog.setOperatorRole(1);
            adminLog.setAction("AI_CONFIG_UPDATE");
            adminLog.setTargetType("sys_config");
            adminLog.setDetail("更新 AI 配置字段：" + String.join(",", changed));
            adminLogMapper.insert(adminLog);
        }
        return R.ok(buildView());
    }

    private Map<String, Object> buildView() {
        Map<String, Object> view = new LinkedHashMap<>();
        String key = aiRuntimeConfig.apiKey();
        boolean hasKey = key != null && !key.isBlank();
        view.put("baseUrl", aiRuntimeConfig.baseUrl());
        view.put("apiKey", hasKey ? "******" : "");
        view.put("hasKey", hasKey);
        view.put("model", aiRuntimeConfig.model());
        view.put("timeout", aiRuntimeConfig.timeout());
        view.put("enabled", aiRuntimeConfig.enabled());
        view.put("configured", aiRuntimeConfig.configured());
        view.put("available", aiRuntimeConfig.available());
        view.put("systemPrompt", sysConfigService.get(SysConfigKey.AI_SYSTEM_PROMPT, ""));
        view.put("publishPrompt", sysConfigService.get(SysConfigKey.AI_PUBLISH_PROMPT, ""));
        view.put("publishDailyLimit", sysConfigService.getInt(SysConfigKey.AI_PUBLISH_DAILY_LIMIT, 50));
        view.put("publishMaxImages", sysConfigService.getInt(SysConfigKey.AI_PUBLISH_MAX_IMAGES, 6));
        view.put("publishMaxImageMb", sysConfigService.getInt(SysConfigKey.AI_PUBLISH_MAX_IMAGE_MB, 10));
        view.put("publishCacheHours", sysConfigService.getInt(SysConfigKey.AI_PUBLISH_CACHE_HOURS, 24));
        view.put("publishMaxImagePixels", sysConfigService.getInt(SysConfigKey.AI_PUBLISH_MAX_IMAGE_PIXELS, 25_000_000));
        view.put("publishMaxImageEdge", sysConfigService.getInt(SysConfigKey.AI_PUBLISH_MAX_IMAGE_EDGE, 2048));
        return view;
    }

    private void updateKey(Long operatorId, String key, String value, List<String> changed, String field) {
        sysConfigService.update(key, value, operatorId);
        changed.add(field);
    }

    /** 兜底校验：仅总管理员（admin_level=2）可操作 */
    private void requireTopAdmin(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null || user.getAdminLevel() == null || user.getAdminLevel() < 2) {
            log.warn("非总管理员尝试访问 AI 配置：userId={}", userId);
            throw new BusinessException(403, "仅总管理员可管理 AI 配置");
        }
    }

    private String str(Object v) {
        return v == null ? "" : String.valueOf(v);
    }

    private int intVal(Object v, int def) {
        if (v == null) return def;
        if (v instanceof Number n) return n.intValue();
        try {
            return Integer.parseInt(String.valueOf(v).trim());
        } catch (Exception e) {
            throw new BusinessException("数值格式非法：" + v);
        }
    }

    private boolean boolVal(Object v, boolean def) {
        if (v == null) return def;
        if (v instanceof Boolean b) return b;
        return Boolean.parseBoolean(String.valueOf(v).trim());
    }
}
