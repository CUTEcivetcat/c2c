-- ============================================================
-- 2026-12-26 用户登录重试设置 + 清理已废弃的轮播图功能
-- 适用库：已按旧版全量脚本初始化的 c2c 库（全新库直接用 init.sql/data.sql 即可，无需执行本文件）
-- 幂等：sys_config 使用 INSERT IGNORE；DROP TABLE IF EXISTS 可重复执行
-- 说明：
--   1. 新增用户登录失败锁定（开关/次数/时长）与用户、管理员登录频率限制（次数/窗口）配置项，
--      管理端「系统设置」可调，运行时热更新；
--   2. 轮播图（banner）功能已废弃，删除 banner 表（如不需要请先备份）。
-- ============================================================

INSERT IGNORE INTO `sys_config` (`config_key`, `config_value`, `remark`) VALUES
('security.admin-login-lock.enabled', 'true', '管理员登录失败锁定开关'),
('security.admin-login-lock.max-attempts', '5', '管理员登录连续失败次数上限（达到后锁定）'),
('security.admin-login-lock.lock-minutes', '15', '管理员登录锁定时长（分钟）'),
('security.admin-login-rate-limit.limit', '10', '管理员登录频率限制：窗口内最大尝试次数'),
('security.admin-login-rate-limit.window-seconds', '60', '管理员登录频率限制：统计窗口（秒）'),
('security.user-login-lock.enabled', 'true', '用户登录失败锁定开关'),
('security.user-login-lock.max-attempts', '5', '用户登录连续失败次数上限（达到后锁定）'),
('security.user-login-lock.lock-minutes', '15', '用户登录锁定时长（分钟）'),
('security.user-login-rate-limit.limit', '10', '用户登录频率限制：窗口内最大尝试次数'),
('security.user-login-rate-limit.window-seconds', '60', '用户登录频率限制：统计窗口（秒）');

DROP TABLE IF EXISTS `banner`;
