-- =============================================================
-- C2C 全量建表脚本（init.sql）
-- 用法：mysql -uroot -p c2c < init.sql   （会清空重建 c2c 库）
-- =============================================================
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;
DROP DATABASE IF EXISTS c2c;
CREATE DATABASE c2c DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE c2c;

-- ==================== 基础表 15 张 ====================

CREATE TABLE `user` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `username` VARCHAR(100) NOT NULL,
  `password` VARCHAR(255) NOT NULL,
  `phone` VARCHAR(20) UNIQUE,
  `email` VARCHAR(100),
  `email_verified` TINYINT DEFAULT 0,
  `openid` VARCHAR(64) COMMENT '微信openid（微信登录唯一标识，可空）',
  `login_source` VARCHAR(20) DEFAULT 'email' COMMENT '注册来源 email/wechat/phone',
  `avatar_url` VARCHAR(500),
  `nickname` VARCHAR(50),
  `nickname_pending` VARCHAR(50) DEFAULT NULL,
  `nickname_status` TINYINT NOT NULL DEFAULT 0,
  `bio` TEXT,
  `gender` TINYINT DEFAULT 0,
  `status` TINYINT DEFAULT 1,
  `role` TINYINT DEFAULT 0,
  `secondary_pwd` VARCHAR(255) COMMENT '二级密码(BCrypt加密)，删除账户等高危操作校验',
  `admin_level` TINYINT NOT NULL DEFAULT 0 COMMENT '管理员等级 0非管理员 1次级·子级管理员 2总管理员admin',
  `admin_perms` VARCHAR(500) COMMENT '管理员权限码(逗号分隔)；admin_level=2 视为全部权限',
  `token_version` INT NOT NULL DEFAULT 0 COMMENT '令牌版本：改密/封禁/角色权限变更时递增，使旧token全部失效',
  `reputation_score` DECIMAL(3,1) DEFAULT 5.0,
  `balance` DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  `last_login_at` DATETIME,
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX `idx_phone` (`phone`),
  INDEX `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `user_address` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `receiver_name` VARCHAR(50) NOT NULL,
  `phone` VARCHAR(20) NOT NULL,
  `province` VARCHAR(50),
  `city` VARCHAR(50),
  `district` VARCHAR(50),
  `detail` VARCHAR(255) NOT NULL,
  `postal_code` VARCHAR(10),
  `is_default` TINYINT DEFAULT 0,
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `category` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `name` VARCHAR(50) NOT NULL,
  `parent_id` BIGINT DEFAULT 0,
  `level` TINYINT DEFAULT 1,
  `sort_order` INT DEFAULT 0,
  `icon_url` VARCHAR(500),
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX `idx_parent_id` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `product` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `seller_id` BIGINT NOT NULL,
  `category_id` BIGINT NOT NULL,
  `title` VARCHAR(200) NOT NULL,
  `description` TEXT,
  `price` DECIMAL(10,2) NOT NULL,
  `original_price` DECIMAL(10,2),
  `condition` TINYINT NOT NULL,
  `status` TINYINT DEFAULT 1,
  `review_reason` VARCHAR(500) DEFAULT NULL,
  `freight_type` TINYINT DEFAULT 1,
  `freight_amount` DECIMAL(10,2) DEFAULT 0,
  `view_count` INT DEFAULT 0,
  `favorite_count` INT DEFAULT 0,
  `location` VARCHAR(100),
  `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 正常 / 1 已删除',
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX `idx_seller_id` (`seller_id`),
  INDEX `idx_is_deleted_status` (`is_deleted`, `status`),
  INDEX `idx_category_status` (`category_id`, `status`),
  INDEX `idx_price` (`price`),
  INDEX `idx_view_count` (`view_count`),
  INDEX `idx_status_created` (`status`, `created_at`),
  -- 全文索引：必须带 ngram 解析器才能按中文切词（默认解析器把整句中文当一个词，搜不到）
  FULLTEXT INDEX `ft_search` (`title`, `description`) WITH PARSER ngram
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `product_image` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `product_id` BIGINT NOT NULL,
  `url` VARCHAR(500) NOT NULL,
  `thumb_url` VARCHAR(500) DEFAULT NULL COMMENT '400px缩略图地址',
  `sort_order` INT DEFAULT 0,
  `is_cover` TINYINT DEFAULT 0,
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX `idx_product_id` (`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `order` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `order_no` VARCHAR(32) NOT NULL UNIQUE,
  `buyer_id` BIGINT NOT NULL,
  `seller_id` BIGINT NOT NULL,
  `product_id` BIGINT NOT NULL,
  `product_title` VARCHAR(200) NOT NULL,
  `product_image` VARCHAR(500),
  `price` DECIMAL(10,2) NOT NULL,
  `freight_amount` DECIMAL(10,2) DEFAULT 0,
  `total_amount` DECIMAL(10,2) NOT NULL,
  `address_id` BIGINT NOT NULL,
  `address_snapshot` JSON,
  `status` TINYINT NOT NULL DEFAULT 0,
  `payment_method` VARCHAR(20),
  `escrow` DECIMAL(10,2) DEFAULT NULL,
  `coupon_id` BIGINT DEFAULT NULL COMMENT '使用的用户券ID(user_coupon.id)',
  `discount_amount` DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '优惠券抵扣金额',
  `payment_time` DATETIME,
  `ship_company` VARCHAR(50),
  `ship_no` VARCHAR(50),
  `ship_time` DATETIME,
  `ship_type` TINYINT DEFAULT 0 COMMENT '发货方式：0 卖家手动 / 1 系统自动（模拟物流）',
  `receive_time` DATETIME,
  `complete_time` DATETIME,
  `cancel_time` DATETIME,
  `cancel_reason` VARCHAR(500),
  `buyer_rated` TINYINT DEFAULT 0,
  `seller_rated` TINYINT DEFAULT 0,
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE INDEX `uk_order_no` (`order_no`),
  INDEX `idx_buyer_status` (`buyer_id`, `status`),
  INDEX `idx_seller_status` (`seller_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `favorite` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `product_id` BIGINT NOT NULL,
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  UNIQUE INDEX `uk_user_product` (`user_id`, `product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `rating` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `order_id` BIGINT NOT NULL,
  `rater_id` BIGINT NOT NULL,
  `rated_user_id` BIGINT NOT NULL,
  `role` TINYINT NOT NULL,
  `score` TINYINT NOT NULL,
  `comment` VARCHAR(500),
  `tags` JSON,
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  UNIQUE INDEX `uk_order_rater` (`order_id`, `rater_id`),
  INDEX `idx_rated_user` (`rated_user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `conversation` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `user1_id` BIGINT NOT NULL,
  `user2_id` BIGINT NOT NULL,
  `product_id` BIGINT,
  `last_message` VARCHAR(500),
  `last_message_time` DATETIME,
  `user1_unread` INT DEFAULT 0,
  `user2_unread` INT DEFAULT 0,
  `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE INDEX `uk_user_product` (`user1_id`, `user2_id`, `product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `message` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `conversation_id` BIGINT NOT NULL,
  `sender_id` BIGINT NOT NULL,
  `receiver_id` BIGINT NOT NULL,
  `content` TEXT NOT NULL,
  `message_type` TINYINT DEFAULT 1,
  `extra` JSON,
  `is_read` TINYINT DEFAULT 0,
  `created_at` DATETIME(3) DEFAULT CURRENT_TIMESTAMP(3),
  INDEX `idx_conversation` (`conversation_id`, `created_at`),
  INDEX `idx_receiver_unread` (`receiver_id`, `is_read`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `product_comment` (
  `id` BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  `product_id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL,
  `parent_id` BIGINT NOT NULL DEFAULT 0,
  `content` VARCHAR(1000) NOT NULL,
  `status` TINYINT NOT NULL DEFAULT 1,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY `idx_product` (`product_id`, `status`),
  KEY `idx_parent` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `product_intent` (
  `id` BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  `product_id` BIGINT NOT NULL,
  `seller_id` BIGINT NOT NULL,
  `buyer_id` BIGINT NOT NULL,
  `message` VARCHAR(500) DEFAULT NULL,
  `expected_price` DECIMAL(10,2) DEFAULT NULL,
  `status` TINYINT NOT NULL DEFAULT 1,
  `seller_reply` VARCHAR(500) DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY `idx_product` (`product_id`),
  KEY `idx_seller` (`seller_id`),
  KEY `idx_buyer` (`buyer_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `report` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `reporter_id` BIGINT NOT NULL,
  `product_id` BIGINT NOT NULL,
  `report_type` TINYINT NOT NULL DEFAULT 1,
  `reason` VARCHAR(500) DEFAULT '',
  `images` VARCHAR(2000) DEFAULT '',
  `status` TINYINT NOT NULL DEFAULT 1,
  `handled_by` BIGINT DEFAULT NULL,
  `handle_remark` VARCHAR(500) DEFAULT '',
  `handled_at` DATETIME DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY `idx_product` (`product_id`),
  KEY `idx_reporter` (`reporter_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `product_appeal` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `product_id` BIGINT NOT NULL,
  `seller_id` BIGINT NOT NULL,
  `appeal_reason` VARCHAR(1000) DEFAULT '',
  `images` VARCHAR(2000) DEFAULT '',
  `status` TINYINT NOT NULL DEFAULT 1,
  `appeal_count` TINYINT NOT NULL DEFAULT 1,
  `handled_by` BIGINT DEFAULT NULL,
  `reply` VARCHAR(500) DEFAULT '',
  `handled_at` DATETIME DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY `idx_product` (`product_id`),
  KEY `idx_seller` (`seller_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `admin_log` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `operator_id` BIGINT DEFAULT NULL,
  `operator_role` TINYINT DEFAULT 0,
  `action` VARCHAR(50) NOT NULL,
  `target_type` VARCHAR(20) NOT NULL,
  `target_id` BIGINT DEFAULT NULL,
  `detail` VARCHAR(1000) DEFAULT '',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY `idx_operator` (`operator_id`),
  KEY `idx_target` (`target_type`, `target_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ==================== 扩展表 3 张 ====================

CREATE TABLE `announcement` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `title` VARCHAR(200) NOT NULL,
  `content` TEXT NOT NULL,
  `type` TINYINT NOT NULL DEFAULT 1,
  `status` TINYINT NOT NULL DEFAULT 1,
  `pinned` TINYINT NOT NULL DEFAULT 0,
  `is_force` TINYINT NOT NULL DEFAULT 0,
  `min_seconds` INT NOT NULL DEFAULT 0,
  `scroll` TINYINT NOT NULL DEFAULT 1,
  `show_on_publish` TINYINT NOT NULL DEFAULT 0,
  `created_by` BIGINT DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY `idx_status_type` (`status`, `type`),
  KEY `idx_force` (`status`, `is_force`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `nickname_audit` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `old_nickname` VARCHAR(50) DEFAULT NULL,
  `new_nickname` VARCHAR(50) NOT NULL,
  `status` TINYINT NOT NULL DEFAULT 0,
  `reason` VARCHAR(500) DEFAULT NULL,
  `handled_by` BIGINT DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `handled_at` DATETIME DEFAULT NULL,
  KEY `idx_user` (`user_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `wallet_log` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `type` VARCHAR(20) NOT NULL,
  `amount` DECIMAL(10,2) NOT NULL,
  `balance_before` DECIMAL(10,2) NOT NULL,
  `balance_after` DECIMAL(10,2) NOT NULL,
  `order_id` BIGINT DEFAULT NULL,
  `remark` VARCHAR(200) DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY `idx_user` (`user_id`),
  KEY `idx_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 系统运行配置：管理端「系统设置」面板可动态调整的安全开关等（运行时经 Redis 缓存读取）
CREATE TABLE `sys_config` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `config_key` VARCHAR(100) NOT NULL COMMENT '配置键',
  `config_value` VARCHAR(500) NOT NULL COMMENT '配置值',
  `remark` VARCHAR(500) DEFAULT NULL COMMENT '配置说明',
  `updated_by` BIGINT DEFAULT NULL COMMENT '最后修改人ID',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY `uk_config_key` (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统运行配置（后台控制面板可动态调整）';

-- 客服知识库：AI 客服的检索源（关键词匹配；管理端二期可维护）
CREATE TABLE `faq` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `question` VARCHAR(200) NOT NULL COMMENT '标准问',
  `answer` TEXT NOT NULL COMMENT '答案',
  `category` VARCHAR(50) DEFAULT NULL COMMENT '分类 交易规则/账号/支付/发货/退款/违规/AI',
  `keywords` VARCHAR(500) DEFAULT NULL COMMENT '检索关键词(逗号分隔)',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '1启用0停用',
  `sort_order` INT DEFAULT 0 COMMENT '排序(小的在前)',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客服知识库(FAQ)';

CREATE TABLE `coupon_template` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `name` VARCHAR(100) NOT NULL COMMENT '券名称',
  `type` TINYINT NOT NULL DEFAULT 1 COMMENT '券类型 1满减 2折扣 3余额券(领取/发放即加余额)',
  `discount_amount` DECIMAL(10,2) NOT NULL COMMENT '满减金额',
  `min_amount` DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '使用门槛(订单金额满此额可用)，0无门槛',
  `category_id` BIGINT NOT NULL DEFAULT 0 COMMENT '适用分类ID(category.id)，0全部分类通用',
  `max_discount_amount` DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '折扣券减免封顶金额，0不封顶',
  `total_count` INT NOT NULL DEFAULT 0 COMMENT '发行总量',
  `claimed_count` INT NOT NULL DEFAULT 0 COMMENT '已领取数',
  `valid_start` DATETIME DEFAULT NULL COMMENT '生效开始',
  `valid_end` DATETIME DEFAULT NULL COMMENT '有效期截止',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '1生效 0停用',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='优惠券模板(批次)';

CREATE TABLE `user_coupon` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `coupon_id` BIGINT NOT NULL COMMENT '券模板ID(coupon_template.id)',
  `user_id` BIGINT NOT NULL COMMENT '持有人',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '0未使用 1已使用 2已过期 3已作废',
  `order_id` BIGINT DEFAULT NULL COMMENT '使用后回填订单ID',
  `discount_amount` DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '本券抵扣金额(快照)',
  `receive_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `use_time` DATETIME DEFAULT NULL,
  `expire_time` DATETIME DEFAULT NULL COMMENT '过期时间',
  UNIQUE KEY `uk_coupon_user` (`coupon_id`, `user_id`),
  KEY `idx_user_status` (`user_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户已领优惠券';

-- 演示银行卡：未接入真实支付/清算业务，仅课程演示用；充值(银行卡方式)与提现均走本模拟流程，不发生真实资金划转
CREATE TABLE `user_bank_card` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL COMMENT '持有人用户ID',
  `card_holder` VARCHAR(50) NOT NULL COMMENT '持卡人姓名',
  `card_no` VARCHAR(30) NOT NULL COMMENT '演示银行卡号(模拟数据, 非真实卡号)',
  `bank_name` VARCHAR(50) DEFAULT NULL COMMENT '开户行',
  `is_default` TINYINT NOT NULL DEFAULT 0 COMMENT '是否默认卡 1是0否',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='演示银行卡(未接真实支付, 仅课程演示; 充值/提现均为模拟流程)';

-- 活动弹窗：管理员配置的活动提示，可绑定优惠券等活动；绑定券时有效期跟随券有效期
CREATE TABLE `activity_popup` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `title` VARCHAR(100) NOT NULL COMMENT '弹窗标题',
  `content` VARCHAR(1000) DEFAULT NULL COMMENT '弹窗内容',
  `image_url` VARCHAR(500) DEFAULT NULL COMMENT '弹窗配图(可空)',
  `coupon_template_id` BIGINT DEFAULT 0 COMMENT '关联券模板ID, 0表示无关联活动',
  `jump_type` VARCHAR(20) NOT NULL DEFAULT 'none' COMMENT '跳转类型 coupon/product/announcement/url/none',
  `jump_target` VARCHAR(200) DEFAULT NULL COMMENT '跳转目标(券/商品/公告ID 或 链接)',
  `valid_start` DATETIME DEFAULT NULL COMMENT '生效开始',
  `valid_end` DATETIME DEFAULT NULL COMMENT '有效期截止; 绑定券时跟随券有效期',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '1展示 0下架',
  `created_by` BIGINT DEFAULT NULL COMMENT '创建人ID',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='活动弹窗(可绑定优惠券等管理员活动)';

-- 用户意见建议反馈：用户提交建议，管理端查看并回复是否采纳
CREATE TABLE `suggestion` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL COMMENT '提交人用户ID',
  `content` VARCHAR(1000) NOT NULL COMMENT '建议/反馈内容',
  `contact` VARCHAR(50) DEFAULT NULL COMMENT '联系方式(可空)',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '1待处理 2已采纳 3未采纳',
  `reply` VARCHAR(1000) DEFAULT NULL COMMENT '管理回复意见',
  `replied_by` BIGINT DEFAULT NULL COMMENT '回复人管理员ID',
  `replied_at` DATETIME DEFAULT NULL COMMENT '回复时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY `idx_user` (`user_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户意见建议反馈(管理端查看并回复是否采纳)';

-- AI 辅助发布调用日志：记录图片指纹、品类、来源、模型、价格区间、耗时、缓存/降级与用户反馈（不存原图与密钥）
CREATE TABLE `ai_publish_log` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL COMMENT '调用用户ID',
  `request_id` VARCHAR(64) NOT NULL COMMENT '请求追踪ID',
  `image_hash` VARCHAR(64) DEFAULT NULL COMMENT '图片内容指纹(多图按顺序拼接后再哈希)',
  `image_count` TINYINT NOT NULL DEFAULT 0 COMMENT '图片数量',
  `category_id` BIGINT DEFAULT NULL COMMENT '用户选择品类(可空)',
  `predicted_category_id` BIGINT DEFAULT NULL COMMENT '模型预测品类',
  `predicted_condition` TINYINT DEFAULT NULL COMMENT '模型预测成色',
  `source` VARCHAR(16) NOT NULL DEFAULT 'rule' COMMENT '来源 model/hybrid/rule',
  `model` VARCHAR(64) DEFAULT NULL COMMENT '模型名',
  `prompt_version` VARCHAR(32) DEFAULT NULL COMMENT '提示词版本',
  `config_version` VARCHAR(64) DEFAULT NULL COMMENT '模型配置版本(不含密钥的哈希)',
  `price_min` DECIMAL(10,2) DEFAULT NULL COMMENT '最低建议价',
  `price_max` DECIMAL(10,2) DEFAULT NULL COMMENT '最高建议价',
  `price_suggest` DECIMAL(10,2) DEFAULT NULL COMMENT '建议价',
  `confidence` DECIMAL(5,4) DEFAULT NULL COMMENT '置信度 0~1',
  `latency_ms` INT NOT NULL DEFAULT 0 COMMENT '端到端耗时(毫秒)',
  `cached` TINYINT NOT NULL DEFAULT 0 COMMENT '是否缓存命中',
  `fallback_reason` VARCHAR(64) DEFAULT NULL COMMENT '降级原因代码',
  `result_json` TEXT COMMENT '返回结果摘要(脱敏, 不存原图与密钥)',
  `accepted` TINYINT DEFAULT NULL COMMENT '用户是否采用',
  `user_edited` TINYINT DEFAULT NULL COMMENT '用户是否修改',
  `final_category_id` BIGINT DEFAULT NULL COMMENT '用户最终分类(反馈)',
  `final_condition` TINYINT DEFAULT NULL COMMENT '用户最终成色(反馈)',
  `final_price` DECIMAL(10,2) DEFAULT NULL COMMENT '用户最终售价(反馈)',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY `uk_request_id` (`request_id`),
  KEY `idx_user_time` (`user_id`, `created_at`),
  KEY `idx_created` (`created_at`),
  KEY `idx_source` (`source`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI辅助发布调用日志';

SET FOREIGN_KEY_CHECKS = 1;
