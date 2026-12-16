-- 模拟物流 + 自动发货（2026-12-16）
-- 1. 订单表增加发货方式字段；2. 新增后台可配置项「订单自动发货分钟数」（0 = 关闭）
-- 幂等：字段/配置已存在时跳过
SET @col_exists := (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'order' AND COLUMN_NAME = 'ship_type');
SET @ddl := IF(@col_exists = 0,
  'ALTER TABLE `order` ADD COLUMN `ship_type` TINYINT DEFAULT 0 COMMENT ''发货方式：0 卖家手动 / 1 系统自动（模拟物流）'' AFTER `ship_time`',
  'SELECT ''ship_type already exists''');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

INSERT IGNORE INTO `sys_config` (`config_key`, `config_value`, `remark`) VALUES
('order.auto-ship-minutes', '10', '订单自动发货：买家付款后超过该分钟数卖家未发货，系统按模拟物流自动发货；0 = 关闭');
