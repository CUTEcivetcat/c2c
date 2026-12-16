package com.c2c.system.constant;

/**
 * 系统运行配置键（sys_config 表 config_key 的集中定义）。
 *
 * <p>配置值由管理端「系统设置」面板动态调整，后端运行时读取；
 * 新增可配置项时：在此加常量 → init.sql/data.sql 加种子行 → 控制面板加交互。</p>
 */
public interface SysConfigKey {

    /** 验证码是否在接口响应中回显（仅本地/演示环境允许开启，生产必须 false） */
    String SMS_ECHO_CODE = "sys.sms-echo-code";

    /** 管理员登录失败锁定开关 */
    String ADMIN_LOGIN_LOCK_ENABLED = "security.admin-login-lock.enabled";

    /** 管理员登录连续失败次数上限（达到后锁定） */
    String ADMIN_LOGIN_LOCK_MAX_ATTEMPTS = "security.admin-login-lock.max-attempts";

    /** 管理员登录锁定时长（分钟） */
    String ADMIN_LOGIN_LOCK_LOCK_MINUTES = "security.admin-login-lock.lock-minutes";

    /** AI 客服总开关 */
    String AI_ASSISTANT_ENABLED = "sys.ai-assistant.enabled";

    /** 单用户每日 AI 客服问答上限 */
    String AI_ASSISTANT_DAILY_LIMIT = "sys.ai-assistant.daily-limit";

    /** AI 模型 OpenAI 兼容 Base URL（运行时热更新，留空走规则引擎） */
    String AI_BASE_URL = "ai.base-url";

    /** AI 模型 API Key（运行时热更新，留空走规则引擎） */
    String AI_API_KEY = "ai.api-key";

    /** AI 模型名（需支持多模态 vision） */
    String AI_MODEL = "ai.model";

    /** AI 调用超时（毫秒） */
    String AI_TIMEOUT = "ai.timeout";

    /** AI 客服系统提示词（运行时热更新；留空使用代码内置默认提示词） */
    String AI_SYSTEM_PROMPT = "ai.system-prompt";

    /** 订单自动发货：买家付款后超过该分钟数卖家未发货，系统按模拟物流自动发货；0 = 关闭 */
    String ORDER_AUTO_SHIP_MINUTES = "order.auto-ship-minutes";
}
