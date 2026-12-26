package com.c2c.common.ratelimit;

import cn.hutool.core.util.StrUtil;
import com.c2c.common.filter.AuthTokenFilter;
import com.c2c.system.service.SysConfigService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * 限流拦截器：对标注 {@link RateLimit} 的 Controller 方法按用户（未登录按 IP）+ 接口计数，
 * Redis INCR 窗口配额，超限返回 429，并在提示语中给出按剩余窗口计算的「X 分钟后重试」。
 *
 * @author wzh
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimitInterceptor implements HandlerInterceptor {

    private static final String KEY_PREFIX = "rl:";

    private final StringRedisTemplate redisTemplate;
    private final SysConfigService sysConfigService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        RateLimit rateLimit = handlerMethod.getMethodAnnotation(RateLimit.class);
        if (rateLimit == null) {
            return true;
        }

        // 静态默认值可被 sys_config 运行时配置覆盖（管理端「系统设置」热更新）
        int limit = rateLimit.limit();
        int windowSec = rateLimit.windowSec();
        String prefix = rateLimit.configPrefix();
        if (StrUtil.isNotBlank(prefix)) {
            limit = Math.max(1, sysConfigService.getInt(prefix + ".limit", limit));
            windowSec = Math.max(1, sysConfigService.getInt(prefix + ".window-seconds", windowSec));
        }

        String identity = resolveIdentity(request);
        String methodKey = handlerMethod.getBeanType().getSimpleName() + "#" + handlerMethod.getMethod().getName();
        String key = KEY_PREFIX + methodKey + ":" + identity;

        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1) {
            redisTemplate.expire(key, Duration.ofSeconds(windowSec));
        }
        if (count != null && count > limit) {
            long retrySeconds = remainingSeconds(key, windowSec);
            long retryMinutes = (retrySeconds + 59) / 60;
            log.warn("接口限流触发: key={}, count={}, limit={}, retryAfter={}s", key, count, limit, retrySeconds);
            response.setHeader("Retry-After", String.valueOf(retrySeconds));
            writeTooManyRequests(response,
                    rateLimit.message().replace("{minutes}", String.valueOf(retryMinutes)));
            return false;
        }
        return true;
    }

    /** 剩余限流时间（秒）：取 Redis 键 TTL，异常或缺失时回退到完整窗口 */
    private long remainingSeconds(String key, int windowSec) {
        try {
            Long ttl = redisTemplate.getExpire(key, TimeUnit.SECONDS);
            if (ttl != null && ttl > 0) {
                return ttl;
            }
        } catch (Exception ignored) {
            // Redis 异常时按完整窗口提示，不阻断限流拦截
        }
        return windowSec;
    }

    /** 限流标识：优先登录用户 ID，未登录回退 IP */
    private String resolveIdentity(HttpServletRequest request) {
        Object userId = request.getAttribute(AuthTokenFilter.ATTR_USER_ID);
        if (userId != null) {
            return "u:" + userId;
        }
        return "ip:" + resolveClientIp(request);
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }
        return request.getRemoteAddr();
    }

    private void writeTooManyRequests(HttpServletResponse response, String message) throws IOException {
        response.setStatus(429);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":429,\"message\":\"" + message + "\",\"data\":null}");
    }
}
