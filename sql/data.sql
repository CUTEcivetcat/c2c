-- =============================================================
-- C2C 全量演示数据（data.sql）
-- 在 init.sql 建表完成后执行
-- 用法：mysql -uroot -p c2c < data.sql
-- =============================================================
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;
USE c2c;
-- 密码初始值为 ：ww123456（所有演示账号统一，含 admin；上线前务必修改）

INSERT INTO `user`
(`id`, `username`, `password`, `phone`, `email`, `email_verified`, `login_source`, `avatar_url`, `nickname`, `bio`, `gender`, `status`, `role`, `admin_level`, `admin_perms`, `reputation_score`, `last_login_at`, `created_at`, `updated_at`)
VALUES
(1, '13800000001', '$2a$10$jBqTdo1bQwxKPxppHH6Ot.Aqr3YHtBNOpx.BloyqFRKkHoIZXQOZS', '13800000001', NULL, 0, 'phone', NULL, '小王', '学生卖家，出闲置', 1, 1, 0, 0, NULL, 5.0, NOW(), NOW(), NOW()),
(2, '13900000001', '$2a$10$jBqTdo1bQwxKPxppHH6Ot.Aqr3YHtBNOpx.BloyqFRKkHoIZXQOZS', '13900000001', NULL, 0, 'phone', NULL, '小李', '学生买家，淘好物', 1, 1, 0, 0, NULL, 4.8, NOW(), NOW(), NOW()),
(3, 'test@qq.com', '$2a$10$jBqTdo1bQwxKPxppHH6Ot.Aqr3YHtBNOpx.BloyqFRKkHoIZXQOZS', NULL, 'test@qq.com', 1, 'email', NULL, '测试用户', '演示账号', 0, 1, 0, 0, NULL, 5.0, NOW(), NOW(), NOW()),
(4, 'admin', '$2a$10$jBqTdo1bQwxKPxppHH6Ot.Aqr3YHtBNOpx.BloyqFRKkHoIZXQOZS', '18800000001', NULL, 0, 'phone', NULL, '管理员', '平台管理员', 1, 1, 1, 2, '*', 5.0, NOW(), NOW(), NOW());

-- -------------------------------------------------------------
-- 收货地址
-- -------------------------------------------------------------
INSERT INTO `user_address`
(`id`, `user_id`, `receiver_name`, `phone`, `province`, `city`, `district`, `detail`, `postal_code`, `is_default`, `created_at`, `updated_at`)
VALUES
(1, 1, '小王', '13800000001', '河南', '郑州', '高新区', '学生公寓A栋101', NULL, 1, NOW(), NOW()),
(2, 2, '小李', '13900000001', '河南', '郑州', '金水区', '学生公寓B栋506', NULL, 1, NOW(), NOW()),
(3, 3, '测试用户', '13900000001', '河南', '郑州', '高新区', '图书馆南门', NULL, 1, NOW(), NOW());

-- -------------------------------------------------------------
-- 商品分类（中文，两级）
-- -------------------------------------------------------------
INSERT INTO `category` (`id`, `name`, `parent_id`, `level`, `sort_order`, `created_at`) VALUES
(1, '书籍', 0, 1, 1, NOW()),
(2, '数码', 0, 1, 2, NOW()),
(3, '手机', 0, 1, 3, NOW()),
(4, '日用', 0, 1, 4, NOW()),
(101, '教材', 1, 2, 1, NOW()),
(102, '英语', 1, 2, 2, NOW()),
(201, '笔记本电脑', 2, 2, 1, NOW()),
(301, '苹果手机', 3, 2, 1, NOW()),
(401, '宿舍用品', 4, 2, 1, NOW());

-- -------------------------------------------------------------
-- 商品
-- -------------------------------------------------------------
INSERT INTO `product`
(`id`, `seller_id`, `category_id`, `title`, `description`, `price`, `original_price`, `condition`, `status`, `freight_type`, `freight_amount`, `view_count`, `favorite_count`, `location`, `created_at`, `updated_at`)
VALUES
(1, 1, 101, '高等数学教材', '期末复习用书，无笔记划痕，几乎全新', 25.00, 49.00, 2, 1, 1, 0, 128, 12, '南校区', NOW(), NOW()),
(2, 1, 201, 'MacBook Pro 2023', '16GB内存 512GB硬盘，成色很好', 8500.00, 12999.00, 2, 1, 1, 0, 320, 28, '北校区', NOW(), NOW()),
(3, 2, 301, 'iPhone 15 Pro 256G', '成色好，带原装盒', 5999.00, 8999.00, 2, 1, 1, 0, 560, 45, '主校区', NOW(), NOW()),
(4, 3, 401, '宿舍台灯', '用了两个月，功能正常', 45.00, 99.00, 2, 1, 1, 0, 45, 3, '宿舍', NOW(), NOW());

-- -------------------------------------------------------------
-- 商品图片（/files/demo/*.jpg 为演示占位路径）
-- -------------------------------------------------------------
INSERT INTO `product_image` (`id`, `product_id`, `url`, `sort_order`, `is_cover`, `created_at`) VALUES
(1, 1, '/files/demo/math.jpg', 0, 1, NOW()),
(2, 2, '/files/demo/macbook.jpg', 0, 1, NOW()),
(3, 3, '/files/demo/iphone.jpg', 0, 1, NOW()),
(4, 4, '/files/demo/lamp.jpg', 0, 1, NOW());

-- -------------------------------------------------------------
-- 订单（已完成：状态 4）
-- -------------------------------------------------------------
INSERT INTO `order`
(`id`, `order_no`, `buyer_id`, `seller_id`, `product_id`, `product_title`, `product_image`, `price`, `freight_amount`, `total_amount`, `address_id`, `address_snapshot`, `status`, `payment_method`, `payment_time`, `ship_company`, `ship_no`, `ship_time`, `receive_time`, `complete_time`, `cancel_time`, `cancel_reason`, `buyer_rated`, `seller_rated`, `created_at`, `updated_at`)
VALUES
(1, '20260615001', 2, 1, 1, '高等数学教材', '/files/demo/math.jpg', 25.00, 0, 25.00, 2, '{"receiverName":"小李","phone":"13900000001","detail":"学生公寓B栋506"}', 4, 'mock', '2026-06-15 10:30:00', '顺丰', 'SF123456789', '2026-06-15 14:00:00', '2026-06-17 09:00:00', '2026-06-17 09:00:00', NULL, NULL, 1, 1, '2026-06-15 10:00:00', NOW());

-- -------------------------------------------------------------
-- 收藏
-- -------------------------------------------------------------
INSERT INTO `favorite` (`id`, `user_id`, `product_id`, `created_at`) VALUES
(1, 1, 3, NOW()),
(2, 2, 2, NOW()),
(3, 3, 4, NOW());

-- -------------------------------------------------------------
-- 评价
-- -------------------------------------------------------------
INSERT INTO `rating` (`id`, `order_id`, `rater_id`, `rated_user_id`, `role`, `score`, `comment`, `tags`, `created_at`) VALUES
(1, 1, 2, 1, 1, 5, '发货快，书很新', '["发货快","书好"]', NOW());

-- -------------------------------------------------------------
-- 会话
-- -------------------------------------------------------------
INSERT INTO `conversation`
(`id`, `user1_id`, `user2_id`, `product_id`, `last_message`, `last_message_time`, `user1_unread`, `user2_unread`, `created_at`, `updated_at`)
VALUES
(1, 1, 2, 3, '还有货吗？', NOW(), 0, 1, NOW(), NOW());

-- -------------------------------------------------------------
-- 消息
-- -------------------------------------------------------------
INSERT INTO `message`
(`id`, `conversation_id`, `sender_id`, `receiver_id`, `content`, `message_type`, `extra`, `is_read`, `created_at`)
VALUES
(1, 1, 2, 1, '你好，iPhone 15 Pro 还有货吗？', 1, NULL, 1, NOW()),
(2, 1, 1, 2, '有的，可以在主校区当面看。', 1, NULL, 0, NOW());

SET FOREIGN_KEY_CHECKS = 1;
-- =============================================================
-- 数据导入完成
-- =============================================================

-- =============================================================
-- 以下为扩充测试数据（与 data-extra.sql 一致；已建库时请单独执行 data-extra.sql）
-- =============================================================
SET FOREIGN_KEY_CHECKS = 0;
USE c2c;

-- -------------------------------------------------------------
-- 补充演示用户（id 5~8）
-- -------------------------------------------------------------
INSERT INTO `user`
(`id`, `username`, `password`, `phone`, `email`, `email_verified`, `login_source`, `avatar_url`, `nickname`, `bio`, `gender`, `status`, `role`, `admin_level`, `admin_perms`, `reputation_score`, `last_login_at`, `created_at`, `updated_at`)
VALUES
(5, '13700000001', '$2a$10$jBqTdo1bQwxKPxppHH6Ot.Aqr3YHtBNOpx.BloyqFRKkHoIZXQOZS', '13700000001', NULL, 0, 'phone', NULL, '张同学', '计算机学院，出考研复习资料', 1, 1, 0, 0, NULL, 5.0, NOW(), NOW(), NOW()),
(6, '13600000001', '$2a$10$jBqTdo1bQwxKPxppHH6Ot.Aqr3YHtBNOpx.BloyqFRKkHoIZXQOZS', '13600000001', NULL, 0, 'phone', NULL, '李学长', '毕业清仓，好价出数码', 1, 1, 0, 0, NULL, 4.9, NOW(), NOW(), NOW()),
(7, '13500000001', '$2a$10$jBqTdo1bQwxKPxppHH6Ot.Aqr3YHtBNOpx.BloyqFRKkHoIZXQOZS', '13500000001', NULL, 0, 'phone', NULL, '王学姐', '学姐闲置，物美价廉', 2, 1, 0, 0, NULL, 4.8, NOW(), NOW(), NOW()),
(8, '13400000001', '$2a$10$jBqTdo1bQwxKPxppHH6Ot.Aqr3YHtBNOpx.BloyqFRKkHoIZXQOZS', '13400000001', NULL, 0, 'phone', NULL, '赵师兄', '机电学院，宿舍神器低价出', 1, 1, 0, 0, NULL, 5.0, NOW(), NOW(), NOW());

-- -------------------------------------------------------------
-- 补充商品（id 5~30，覆盖教材/英语/笔记本电脑/苹果手机/宿舍用品全部分类）
-- -------------------------------------------------------------
INSERT INTO `product`
(`id`, `seller_id`, `category_id`, `title`, `description`, `price`, `original_price`, `condition`, `status`, `freight_type`, `freight_amount`, `view_count`, `favorite_count`, `location`, `created_at`, `updated_at`)
VALUES
-- 教材(101)
(5,  1, 101, '线性代数辅导讲义', '考研/期末复习用，笔记少，近全新', 15.00, 29.00, 2, 1, 1, 0, 88, 6, '南校区', NOW(), NOW()),
(6,  2, 101, 'C语言程序设计', '第四版教材，无折页无划痕', 18.00, 45.00, 1, 1, 1, 0, 156, 12, '主校区', NOW(), NOW()),
(7,  5, 101, '数据结构（C语言版）', '考研用书，附课后题答案，部分笔记', 20.00, 49.00, 2, 1, 1, 0, 202, 18, '北校区', NOW(), NOW()),
(8,  6, 101, '高等数学同济第七版', '上下册合售，有少量铅笔笔记', 16.00, 58.00, 3, 1, 1, 0, 74, 5, '南校区', NOW(), NOW()),
(9,  7, 101, '大学物理教材', '第二版，期末后闲置', 14.00, 52.00, 2, 1, 1, 0, 63, 4, '主校区', NOW(), NOW()),
(10, 8, 101, '机械制图习题集', '全新未写过', 12.00, 30.00, 1, 1, 1, 0, 45, 3, '北校区', NOW(), NOW()),
-- 英语(102)
(11, 5, 102, '新概念英语第二册', '正版，附配套练习册', 22.00, 55.00, 2, 1, 1, 0, 98, 7, '主校区', NOW(), NOW()),
(12, 6, 102, '考研英语词汇5500', '恋练有词，可扫码听音频', 19.00, 68.00, 2, 1, 1, 0, 167, 15, '南校区', NOW(), NOW()),
(13, 7, 102, '四级真题详解', '近五年真题+解析，字迹干净', 10.00, 35.00, 3, 1, 1, 0, 210, 22, '北校区', NOW(), NOW()),
(14, 8, 102, '雅思词汇红宝书', '出国备考，附自测本', 25.00, 60.00, 2, 1, 1, 0, 58, 4, '主校区', NOW(), NOW()),
-- 笔记本电脑(201)
(15, 1, 201, 'MacBook Air M2 8+256', '24年购入，无磕碰，电池循环40次，箱说全', 5200.00, 7999.00, 2, 1, 1, 0, 421, 38, '南校区', NOW(), NOW()),
(16, 2, 201, '联想小新Pro14', '16G+512G，办公学习够用，无维修史', 3200.00, 5699.00, 3, 1, 1, 0, 356, 30, '主校区', NOW(), NOW()),
(17, 5, 201, '华为MateBook 14', '2023款，2K触控屏，轻薄便携', 3800.00, 6099.00, 2, 1, 1, 0, 289, 24, '北校区', NOW(), NOW()),
(18, 6, 201, 'ThinkPad X1 Carbon', '商务轻薄本，指纹解锁，成色好', 4500.00, 12999.00, 3, 1, 1, 0, 178, 15, '南校区', NOW(), NOW()),
(19, 7, 201, '戴尔灵越15', '游戏办公两用，送无线鼠标', 2600.00, 4999.00, 4, 1, 1, 0, 132, 11, '宿舍', NOW(), NOW()),
-- 苹果手机(301)
(20, 2, 301, 'iPhone 14 128G', '国行双卡，电池健康89%，带壳带膜', 3499.00, 5999.00, 2, 1, 1, 0, 486, 42, '主校区', NOW(), NOW()),
(21, 5, 301, 'iPhone 13 128G', '蓝色，成色好，无暗病', 2599.00, 5999.00, 3, 1, 1, 0, 398, 33, '北校区', NOW(), NOW()),
(22, 6, 301, 'iPhone 12 64G', '自用一年半，功能正常，屏有细微划痕', 1999.00, 6299.00, 3, 1, 1, 0, 244, 19, '南校区', NOW(), NOW()),
(23, 7, 301, 'iPhone 15 256G', '2024年激活，全套配件，电池健康100%', 4899.00, 6999.00, 1, 1, 1, 0, 312, 27, '主校区', NOW(), NOW()),
-- 宿舍用品(401)
(24, 3, 401, '宿舍折叠桌', '床上小桌板，可调角度，用了一个月', 38.00, 89.00, 2, 1, 1, 0, 96, 8, '宿舍', NOW(), NOW()),
(25, 8, 401, '床帘三件套', '遮光款，宿舍单人床适用', 45.00, 129.00, 3, 1, 1, 0, 71, 6, '宿舍', NOW(), NOW()),
(26, 5, 401, 'USB小风扇', '三档风力，Type-C充电，静音', 15.00, 39.00, 2, 1, 1, 0, 88, 7, '宿舍', NOW(), NOW()),
(27, 6, 401, '桌面收纳盒', '三层抽屉式透明，收纳神器', 12.00, 29.00, 1, 1, 1, 0, 54, 4, '宿舍', NOW(), NOW()),
(28, 7, 401, '公牛插线板', '6位总控，带USB口，宿舍限电可用', 25.00, 59.00, 2, 1, 1, 0, 67, 5, '宿舍', NOW(), NOW()),
(29, 8, 401, '保温壶', '1.5L大容量，保温12小时', 30.00, 79.00, 3, 1, 1, 0, 49, 3, '宿舍', NOW(), NOW()),
(30, 3, 401, '宿舍小夜灯', '触控调光，USB供电，暖光', 9.00, 25.00, 1, 1, 1, 0, 103, 9, '宿舍', NOW(), NOW());

-- -------------------------------------------------------------
-- 补充商品图片（/files/demo/*.jpg 为演示占位路径）
-- -------------------------------------------------------------
INSERT INTO `product_image` (`id`, `product_id`, `url`, `sort_order`, `is_cover`, `created_at`) VALUES
(5, 5, '/files/demo/linear.jpg', 0, 1, NOW()),
(6, 6, '/files/demo/c.jpg', 0, 1, NOW()),
(7, 7, '/files/demo/ds.jpg', 0, 1, NOW()),
(8, 8, '/files/demo/math2.jpg', 0, 1, NOW()),
(9, 9, '/files/demo/physics.jpg', 0, 1, NOW()),
(10, 10, '/files/demo/drawing.jpg', 0, 1, NOW()),
(11, 11, '/files/demo/nce.jpg', 0, 1, NOW()),
(12, 12, '/files/demo/vocab.jpg', 0, 1, NOW()),
(13, 13, '/files/demo/cet4.jpg', 0, 1, NOW()),
(14, 14, '/files/demo/ielts.jpg', 0, 1, NOW()),
(15, 15, '/files/demo/mba.jpg', 0, 1, NOW()),
(16, 16, '/files/demo/xiaoxin.jpg', 0, 1, NOW()),
(17, 17, '/files/demo/matebook.jpg', 0, 1, NOW()),
(18, 18, '/files/demo/thinkpad.jpg', 0, 1, NOW()),
(19, 19, '/files/demo/dell.jpg', 0, 1, NOW()),
(20, 20, '/files/demo/iphone14.jpg', 0, 1, NOW()),
(21, 21, '/files/demo/iphone13.jpg', 0, 1, NOW()),
(22, 22, '/files/demo/iphone12.jpg', 0, 1, NOW()),
(23, 23, '/files/demo/iphone15.jpg', 0, 1, NOW()),
(24, 24, '/files/demo/table.jpg', 0, 1, NOW()),
(25, 25, '/files/demo/curtain.jpg', 0, 1, NOW()),
(26, 26, '/files/demo/fan.jpg', 0, 1, NOW()),
(27, 27, '/files/demo/box.jpg', 0, 1, NOW()),
(28, 28, '/files/demo/socket.jpg', 0, 1, NOW()),
(29, 29, '/files/demo/thermos.jpg', 0, 1, NOW()),
(30, 30, '/files/demo/nightlight.jpg', 0, 1, NOW());

-- -------------------------------------------------------------
-- 补充收藏
-- -------------------------------------------------------------
INSERT INTO `favorite` (`id`, `user_id`, `product_id`, `created_at`) VALUES
(4, 1, 15, NOW()),
(5, 2, 21, NOW()),
(6, 3, 24, NOW()),
(7, 5, 17, NOW()),
(8, 6, 20, NOW());

-- -------------------------------------------------------------
-- 补充购买意向（询价/砍价）
-- -------------------------------------------------------------
INSERT INTO `product_intent`
(`id`, `product_id`, `seller_id`, `buyer_id`, `message`, `expected_price`, `status`, `seller_reply`, `created_at`, `updated_at`)
VALUES
(1, 20, 2, 1, '3500能出吗？可以当面交易', 3400.00, 1, NULL, NOW(), NOW()),
(2, 15, 1, 2, '5200可以小刀一下吗？', 5000.00, 2, '最多5100，支持面交验机', NOW(), NOW()),
(3, 24, 3, 5, '折叠桌还在吗？', 35.00, 1, NULL, NOW(), NOW());

-- -------------------------------------------------------------
-- 首页轮播图（banner）
-- -------------------------------------------------------------
INSERT INTO `banner` (`id`, `title`, `image_url`, `link_url`, `sort_order`, `status`, `created_at`, `updated_at`) VALUES
(1, '开学季 · 数码好物专场', '/files/banners/banner-digital.png', '/pages/product/detail?id=24', 1, 1, NOW(), NOW()),
(2, '宿舍收纳神器 · 二手价带走', '/files/banners/banner-storage.png', '/pages/product/detail?id=27', 2, 1, NOW(), NOW()),
(3, '考研资料一站备齐', '/files/demo/cet4.jpg', '/pages/product/detail?id=13', 3, 1, NOW(), NOW());

-- -------------------------------------------------------------
-- 公告（登录弹窗 + 滚动公告）
-- -------------------------------------------------------------
INSERT INTO `announcement` (`id`, `title`, `content`, `type`, `status`, `pinned`, `is_force`, `min_seconds`, `scroll`, `show_on_publish`, `created_by`, `created_at`, `updated_at`) VALUES
(1, '欢迎使用青禾集市', '亲爱的同学，欢迎来到青禾集市！\n\n在这里你可以：\n1. 发布闲置，让物品继续流转；\n2. 淘到物美价廉的二手好物；\n3. 站内私信沟通，安全交易。\n\n请遵守平台规则，诚信交易，共同维护绿色低碳的校园循环经济。', 1, 1, 1, 1, 3, 1, 0, 1, NOW(), NOW()),
(2, '闲置发布小贴士', '拍照清晰、描述如实，标注成色与入手时间，商品更容易被淘到；支持价格面议，站内私信沟通即可。', 3, 1, 0, 0, 3, 1, 0, 1, NOW(), NOW()),
(3, '平台交易公约', '请走平台担保交易，勿私下转账；收到商品后及时确认收货，如有纠纷可联系客服介入处理。', 2, 1, 0, 0, 3, 1, 0, 1, NOW(), NOW());

-- 全部用户（含扩充用户 5~8）各充值 100 元余额
UPDATE `user` SET `balance` = 100.00 WHERE `id` <= 8 AND `balance` = 0;

-- -------------------------------------------------------------
-- 系统运行配置（管理端「系统设置」面板可调；默认值均为安全取向）
-- -------------------------------------------------------------
INSERT INTO `sys_config` (`config_key`, `config_value`, `remark`) VALUES
('sys.sms-echo-code', 'false', '验证码是否在接口响应中回显（仅本地/演示环境允许开启，生产必须关闭）'),
('security.admin-login-lock.enabled', 'true', '管理员登录失败锁定开关'),
('security.admin-login-lock.max-attempts', '5', '管理员登录连续失败次数上限（达到后锁定）'),
('security.admin-login-lock.lock-minutes', '15', '管理员登录锁定时长（分钟）');

-- -------------------------------------------------------------
-- 平台助手账号（AI 客服对端，id 固定 90000001；不参与登录与统计）
-- -------------------------------------------------------------
INSERT INTO `user`
(`id`, `username`, `password`, `phone`, `email`, `email_verified`, `login_source`, `avatar_url`, `nickname`, `bio`, `gender`, `status`, `role`, `admin_level`, `admin_perms`, `reputation_score`, `last_login_at`, `created_at`, `updated_at`)
VALUES
(90000001, 'assistant', '$2a$10$jBqTdo1bQwxKPxppHH6Ot.Aqr3YHtBNOpx.BloyqFRKkHoIZXQOZS', NULL, NULL, 0, 'email', NULL, '青禾助手', '平台官方 AI 助手', 0, 1, 0, 0, NULL, 5.0, NOW(), NOW(), NOW());

-- -------------------------------------------------------------
-- 客服知识库 FAQ（AI 客服检索源：关键词命中即答，未命中走大模型）
-- -------------------------------------------------------------
INSERT INTO `faq` (`question`, `answer`, `category`, `keywords`, `status`, `sort_order`) VALUES
('如何发布商品？', '点击底部"发布"或首页右上角"发布"按钮，上传商品图片（可先用 AI 智能填写自动生成标题/描述/建议价），填写价格与分类后提交即可。', '交易规则', '发布,卖东西,上架,怎么卖', 1, 1),
('发布商品收费吗？', '完全免费。平台不向卖家收取发布费与成交佣金（演示环境）。', '交易规则', '收费,免费,佣金,费用', 1, 2),
('下单后多久要付款？', '下单后 30 分钟内完成支付，超时未支付订单会自动取消，商品恢复在售。', '交易规则', '付款时间,多久付款,超时,取消', 1, 3),
('下单后可以取消吗？', '未支付和已支付（卖家未发货）的订单都可以取消：已支付订单取消后款项全额退回余额。已发货订单不能取消，如有问题请联系卖家协商或发起举报。', '交易规则', '取消订单,退款,不要了', 1, 4),
('卖家一直不发货怎么办？', '已支付订单若卖家迟迟不发货，可在订单页"联系对方"催促，或通过平台助手/举报入口反馈，管理员会介入处理。', '交易规则', '不发货,催发货,卖家不理', 1, 5),
('如何收货确认？', '收到商品并确认无误后，在订单详情点击"确认收货"，平台将把托管资金打给卖家，交易完成。', '交易规则', '确认收货,收货,打款', 1, 6),
('交易完成后还能退款吗？', '交易完成后资金已结算给卖家，退款需与卖家自行协商；如遇商品与描述严重不符，可发起举报由平台介入。', '退款', '退款,退货,售后', 1, 7),
('余额怎么充值？', '进入"我的钱包"点击充值输入金额即可（演示环境为模拟充值）。', '支付', '充值,余额,钱包', 1, 8),
('支付时提示余额不足？', '请先在"我的钱包"充值足够金额再支付；演示环境单笔充值上限 99999 元。', '支付', '余额不足,支付失败', 1, 9),
('支付的钱到哪了？', '支付后资金进入平台托管，确认收货后才打给卖家；交易取消则全额退回买家余额，全程可在钱包流水查看。', '支付', '托管,资金安全,钱在哪', 1, 10),
('忘记密码怎么办？', '登录页点击"忘记密码"，通过注册手机号/邮箱接收验证码即可重置。', '账号', '忘记密码,重置密码,找回', 1, 11),
('如何修改昵称？', '进入"个人中心 → 编辑资料"修改；昵称需通过平台审核后生效。', '账号', '改昵称,昵称审核', 1, 12),
('如何绑定微信/邮箱？', '个人中心可绑定邮箱；微信需在小程序端登录后按提示绑定。', '账号', '绑定,微信,邮箱', 1, 13),
('账号被封禁了怎么办？', '封禁通常因违规操作（虚假商品、欺诈等）。如有异议，可通过"我的整改申诉"提交申诉，管理员复核后解封。', '账号', '封禁,封号,申诉', 1, 14),
('收货地址怎么管理？', '"个人中心 → 收货地址"可新增/编辑/删除地址，下单时选择即可；建议设置一个默认地址。', '交易规则', '地址,收货地址', 1, 15),
('可以匿名交易吗？', '平台以信誉分与实名手机号为基础保障交易安全，不支持匿名发布与交易。', '交易规则', '匿名,隐私', 1, 16),
('商品被违规下架了怎么办？', '可在"我的整改申诉"中提交整改说明与图片，审核通过后将恢复上架；多次违规可能影响账号信誉。', '违规', '违规,下架,整改,申诉', 1, 17),
('如何举报违规商品？', '商品详情页底部"举报该商品"选择原因提交；管理端与审核工作台会及时处理。', '违规', '举报,违规商品', 1, 18),
('遇到骗子/诱导站外交易？', '切勿脱离平台交易。如遇诱导加微信/QQ 付款等行为，立即举报，平台将封禁对方账号。', '违规', '骗子,站外,诈骗,安全', 1, 19),
('AI 智能发布怎么用？', '发布页上传首图后点"✨ AI 智能填写"，自动生成标题/描述/分类与建议价，确认或修改后提交。未配置大模型时自动使用本地规则引擎估价。', 'AI', 'AI,智能发布,拍照,估价', 1, 20),
('平台助手能做什么？', '我可以查你的订单状态、回答交易规则问题、找商品与公告；输入"人工"可了解如何联系管理员。', 'AI', '助手,你会什么,功能', 1, 21),
('如何联系人工客服？', '交易纠纷/举报处理由平台管理员负责：商品页"举报"、订单页"联系对方"、管理端申诉入口均可触达；紧急问题可咨询学校平台运营同学。', '交易规则', '人工,客服,管理员,联系', 1, 22),
('订单号在哪里看？', '订单详情页顶部可复制订单号；售后沟通时提供订单号能更快定位问题。', '交易规则', '订单号,查订单', 1, 23),
('为什么我的商品没人看？', '建议：标题写清品牌型号、补充多角度实拍图、定价参考 AI 建议价与同分类已售价、选择正确分类。', '交易规则', '没人买,浏览量,曝光', 1, 24),
('可以砍价吗？', '可以！商品详情页"我想要"可向卖家留言询价或出价，卖家回复后你们可在私信中沟通。', '交易规则', '砍价,议价,便宜', 1, 25),
('手续费/邮费谁承担？', '发布时可选择包邮或买家承担运费，商品页会明确标注；平台本身不收取交易手续费。', '交易规则', '运费,邮费,手续费', 1, 26),
('如何判断卖家可不可靠？', '看三点：信誉分（交易评价累计）、历史发布商品、实名绑定情况；平台托管资金保障付款安全，切勿站外转账。', '交易规则', '可靠,信誉,骗子识别', 1, 27),
('小程序和网页数据互通吗？', '互通。同一账号在小程序与网页端的商品、订单、钱包、消息完全同步。', '账号', '小程序,网页,同步,互通', 1, 28),
('AI 客服的回答准吗？', '规则类回答来自平台官方 FAQ；订单等实时数据来自你的真实数据。AI 生成内容仅供参考，以页面实际显示为准。', 'AI', 'AI准吗,机器人', 1, 29),
('低碳减排量怎么算的？', '按商品分类系数估算（如数码 10kg CO₂e/件），在个人中心"我的环保贡献"查看；口径为平台估算，数据来自真实成交。', '交易规则', '低碳,减排,环保', 1, 30);

-- 系统配置：AI 客服总开关与限频（管理端「系统设置」可调）
INSERT INTO `sys_config` (`config_key`, `config_value`, `remark`) VALUES
('sys.ai-assistant.enabled', 'true', 'AI 客服总开关（关闭则助手提示维护中）'),
('sys.ai-assistant.daily-limit', '30', '单用户每日 AI 客服问答上限（0=不限次数）');

-- AI 模型接入配置（管理端「AI 接入配置」页可调，运行时热更新；留空 Base URL/Key 走本地规则引擎）
INSERT INTO `sys_config` (`config_key`, `config_value`, `remark`) VALUES
('ai.base-url', '', 'OpenAI 兼容接口 Base URL，如 https://ark.cn-beijing.volces.com/api/v3'),
('ai.api-key', '', '模型 API Key（留空 = 规则引擎模式，不发起真实调用）'),
('ai.model', 'doubao-1-5-vision-pro-250828', '模型名（客服与多模态发布共用，需支持 vision）'),
('ai.timeout', '15000', '模型调用超时（毫秒）'),
('ai.system-prompt', '', 'AI 客服系统提示词（留空 = 使用代码内置默认；管理端「AI 接入配置」可热更新）');

-- -------------------------------------------------------------
-- 订单自动发货配置（模拟物流；0 = 关闭，管理端「系统设置」可改）
-- 生效：后端 OrderAutoShipTask 每 60 秒按该值扫描已支付未发货订单
INSERT IGNORE INTO `sys_config` (`config_key`, `config_value`, `remark`) VALUES
('order.auto-ship-minutes', '10', '订单自动发货：买家付款后超过该分钟数卖家未发货，系统按模拟物流自动发货；0 = 关闭');

-- =============================================================
-- 演示数据补充（用户 / 分类 / 商品 / 公告 / 优惠券 / 活动弹窗 / 收藏）
-- 全部语句幂等，可重复执行；用户密码统一为 ww123456
-- =============================================================
-- 演示数据补充（2026-12-16）：用户 / 分类 / 商品 / 公告 / 优惠券 / 活动弹窗 / 收藏
-- 全部语句幂等，可重复执行。用户密码统一为 ww123456
SET NAMES utf8mb4;

-- 1. 用户
INSERT IGNORE INTO `user` (`id`,`username`,`password`,`phone`,`nickname`,`bio`,`gender`,`status`,`role`,`balance`,`reputation_score`,`created_at`) VALUES (10001,'13300000001','$2a$10$jBqTdo1bQwxKPxppHH6Ot.Aqr3YHtBNOpx.BloyqFRKkHoIZXQOZS','13300000001','陈同学','大三软工，出闲置数码，可自提',1,1,0,120.0,4.9, NOW() - INTERVAL 29 DAY);
INSERT IGNORE INTO `user` (`id`,`username`,`password`,`phone`,`nickname`,`bio`,`gender`,`status`,`role`,`balance`,`reputation_score`,`created_at`) VALUES (10002,'13300000002','$2a$10$jBqTdo1bQwxKPxppHH6Ot.Aqr3YHtBNOpx.BloyqFRKkHoIZXQOZS','13300000002','周学姐','外语学院，英语资料低价出',2,1,0,80.0,4.9, NOW() - INTERVAL 76 DAY);
INSERT IGNORE INTO `user` (`id`,`username`,`password`,`phone`,`nickname`,`bio`,`gender`,`status`,`role`,`balance`,`reputation_score`,`created_at`) VALUES (10003,'13300000003','$2a$10$jBqTdo1bQwxKPxppHH6Ot.Aqr3YHtBNOpx.BloyqFRKkHoIZXQOZS','13300000003','刘同学','机械学院，教材和工具书',1,1,0,60.0,4.9, NOW() - INTERVAL 46 DAY);
INSERT IGNORE INTO `user` (`id`,`username`,`password`,`phone`,`nickname`,`bio`,`gender`,`status`,`role`,`balance`,`reputation_score`,`created_at`) VALUES (10004,'13300000004','$2a$10$jBqTdo1bQwxKPxppHH6Ot.Aqr3YHtBNOpx.BloyqFRKkHoIZXQOZS','13300000004','孙学姐','经管学院，日用好物',2,1,0,150.0,4.9, NOW() - INTERVAL 116 DAY);
INSERT IGNORE INTO `user` (`id`,`username`,`password`,`phone`,`nickname`,`bio`,`gender`,`status`,`role`,`balance`,`reputation_score`,`created_at`) VALUES (10005,'13300000005','$2a$10$jBqTdo1bQwxKPxppHH6Ot.Aqr3YHtBNOpx.BloyqFRKkHoIZXQOZS','13300000005','吴师兄','研究生毕业，清仓笔记本',1,1,0,200.0,4.9, NOW() - INTERVAL 90 DAY);
INSERT IGNORE INTO `user` (`id`,`username`,`password`,`phone`,`nickname`,`bio`,`gender`,`status`,`role`,`balance`,`reputation_score`,`created_at`) VALUES (10006,'13300000006','$2a$10$jBqTdo1bQwxKPxppHH6Ot.Aqr3YHtBNOpx.BloyqFRKkHoIZXQOZS','13300000006','郑同学','艺术学院，耳机音箱',1,1,0,90.0,4.9, NOW() - INTERVAL 87 DAY);
INSERT IGNORE INTO `user` (`id`,`username`,`password`,`phone`,`nickname`,`bio`,`gender`,`status`,`role`,`balance`,`reputation_score`,`created_at`) VALUES (10007,'13300000007','$2a$10$jBqTdo1bQwxKPxppHH6Ot.Aqr3YHtBNOpx.BloyqFRKkHoIZXQOZS','13300000007','冯学姐','体育学院，运动装备',2,1,0,110.0,4.9, NOW() - INTERVAL 100 DAY);
INSERT IGNORE INTO `user` (`id`,`username`,`password`,`phone`,`nickname`,`bio`,`gender`,`status`,`role`,`balance`,`reputation_score`,`created_at`) VALUES (10008,'13300000008','$2a$10$jBqTdo1bQwxKPxppHH6Ot.Aqr3YHtBNOpx.BloyqFRKkHoIZXQOZS','13300000008','褚同学','大二，手机和配件',1,1,0,70.0,4.9, NOW() - INTERVAL 112 DAY);
INSERT IGNORE INTO `user` (`id`,`username`,`password`,`phone`,`nickname`,`bio`,`gender`,`status`,`role`,`balance`,`reputation_score`,`created_at`) VALUES (10009,'13300000009','$2a$10$jBqTdo1bQwxKPxppHH6Ot.Aqr3YHtBNOpx.BloyqFRKkHoIZXQOZS','13300000009','蒋学姐','期末整理宿舍，低价出',2,1,0,130.0,4.9, NOW() - INTERVAL 83 DAY);
INSERT IGNORE INTO `user` (`id`,`username`,`password`,`phone`,`nickname`,`bio`,`gender`,`status`,`role`,`balance`,`reputation_score`,`created_at`) VALUES (10010,'13300000010','$2a$10$jBqTdo1bQwxKPxppHH6Ot.Aqr3YHtBNOpx.BloyqFRKkHoIZXQOZS','13300000010','韩同学','数码爱好者，只出自用好物',1,1,0,160.0,4.9, NOW() - INTERVAL 80 DAY);

-- 2. 分类
INSERT IGNORE INTO `category` (`id`,`name`,`parent_id`,`level`,`sort_order`) VALUES (202,'平板电脑',2,2,2);
INSERT IGNORE INTO `category` (`id`,`name`,`parent_id`,`level`,`sort_order`) VALUES (203,'耳机音箱',2,2,3);
INSERT IGNORE INTO `category` (`id`,`name`,`parent_id`,`level`,`sort_order`) VALUES (302,'安卓手机',3,2,2);
INSERT IGNORE INTO `category` (`id`,`name`,`parent_id`,`level`,`sort_order`) VALUES (402,'运动户外',4,2,2);
INSERT IGNORE INTO `category` (`id`,`name`,`parent_id`,`level`,`sort_order`) VALUES (103,'考试考证',1,2,3);
INSERT IGNORE INTO `category` (`id`,`name`,`parent_id`,`level`,`sort_order`) VALUES (104,'小说杂志',1,2,4);
INSERT IGNORE INTO `category` (`id`,`name`,`parent_id`,`level`,`sort_order`) VALUES (403,'文具办公用品',4,2,3);
INSERT IGNORE INTO `category` (`id`,`name`,`parent_id`,`level`,`sort_order`) VALUES (404,'健身器材',4,2,4);
INSERT IGNORE INTO `category` (`id`,`name`,`parent_id`,`level`,`sort_order`) VALUES (405,'球类',4,2,5);
INSERT IGNORE INTO `category` (`id`,`name`,`parent_id`,`level`,`sort_order`) VALUES (204,'键盘鼠标',2,2,4);
INSERT IGNORE INTO `category` (`id`,`name`,`parent_id`,`level`,`sort_order`) VALUES (205,'充电配件',2,2,5);
INSERT IGNORE INTO `category` (`id`,`name`,`parent_id`,`level`,`sort_order`) VALUES (5,'其他',0,2,5);
INSERT IGNORE INTO `category` (`id`,`name`,`parent_id`,`level`,`sort_order`) VALUES (501,'其他闲置',5,2,1);

-- 3. 商品 + 封面图（图片复用现有演示图，新分类用占位图）
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10003,101,'概率论与数理统计 教材','浙大版，有少量铅笔笔记，可擦除',12,39,3,1,1,0,276,25,'景华校区', NOW() - INTERVAL 11 DAY - INTERVAL 19 HOUR, NOW() - INTERVAL 11 DAY - INTERVAL 19 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='概率论与数理统计 教材' AND `seller_id`=10003);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/math2.jpg',1,0 FROM `product` p WHERE p.`title`='概率论与数理统计 教材' AND p.`seller_id`=10003 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10003,101,'复变函数与积分变换','工科必修，书角轻微磨损',8,29,3,1,1,0,71,2,'景华校区', NOW() - INTERVAL 58 DAY - INTERVAL 21 HOUR, NOW() - INTERVAL 58 DAY - INTERVAL 21 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='复变函数与积分变换' AND `seller_id`=10003);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/math.jpg',1,0 FROM `product` p WHERE p.`title`='复变函数与积分变换' AND p.`seller_id`=10003 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10001,101,'Python编程：从入门到实践','第三版，无笔记，附练习答案',25,79,2,1,1,0,441,22,'南校区', NOW() - INTERVAL 55 DAY - INTERVAL 9 HOUR, NOW() - INTERVAL 55 DAY - INTERVAL 9 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='Python编程：从入门到实践' AND `seller_id`=10001);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/c.jpg',1,0 FROM `product` p WHERE p.`title`='Python编程：从入门到实践' AND p.`seller_id`=10001 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10001,101,'Java核心技术 卷I','第11版，九成新，考研复试用过',35,119,2,1,1,0,461,20,'北校区', NOW() - INTERVAL 42 DAY - INTERVAL 21 HOUR, NOW() - INTERVAL 42 DAY - INTERVAL 21 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='Java核心技术 卷I' AND `seller_id`=10001);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/ds.jpg',1,0 FROM `product` p WHERE p.`title`='Java核心技术 卷I' AND p.`seller_id`=10001 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10005,101,'操作系统导论','哈工大翻译版，书脊完好',28,69,2,1,1,0,373,26,'北校区', NOW() - INTERVAL 54 DAY - INTERVAL 19 HOUR, NOW() - INTERVAL 54 DAY - INTERVAL 19 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='操作系统导论' AND `seller_id`=10005);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/ds.jpg',1,0 FROM `product` p WHERE p.`title`='操作系统导论' AND p.`seller_id`=10005 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10005,101,'计算机网络：自顶向下方法','第8版，重点章节有荧光笔标记',22,89,3,1,1,0,217,9,'南校区', NOW() - INTERVAL 29 DAY - INTERVAL 15 HOUR, NOW() - INTERVAL 29 DAY - INTERVAL 15 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='计算机网络：自顶向下方法' AND `seller_id`=10005);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/ds.jpg',1,0 FROM `product` p WHERE p.`title`='计算机网络：自顶向下方法' AND p.`seller_id`=10005 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10003,101,'线性代数 同济第六版','有笔记，介意勿拍',10,35,4,1,1,0,497,29,'景华校区', NOW() - INTERVAL 8 DAY - INTERVAL 3 HOUR, NOW() - INTERVAL 8 DAY - INTERVAL 3 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='线性代数 同济第六版' AND `seller_id`=10003);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/linear.jpg',1,0 FROM `product` p WHERE p.`title`='线性代数 同济第六版' AND p.`seller_id`=10003 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10003,101,'机械设计基础','课后题做过一部分，答案单独发',15,49,3,1,1,0,413,31,'主校区', NOW() - INTERVAL 14 DAY - INTERVAL 16 HOUR, NOW() - INTERVAL 14 DAY - INTERVAL 16 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='机械设计基础' AND `seller_id`=10003);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/drawing.jpg',1,0 FROM `product` p WHERE p.`title`='机械设计基础' AND p.`seller_id`=10003 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10004,101,'西方经济学 微观部分','高鸿业版，几乎全新',14,45,2,1,1,0,65,5,'开元校区', NOW() - INTERVAL 53 DAY - INTERVAL 1 HOUR, NOW() - INTERVAL 53 DAY - INTERVAL 1 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='西方经济学 微观部分' AND `seller_id`=10004);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/math2.jpg',1,0 FROM `product` p WHERE p.`title`='西方经济学 微观部分' AND p.`seller_id`=10004 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10004,101,'市场营销学','有重点划线，不影响阅读',9,42,3,1,1,0,320,15,'北校区', NOW() - INTERVAL 40 DAY - INTERVAL 5 HOUR, NOW() - INTERVAL 40 DAY - INTERVAL 5 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='市场营销学' AND `seller_id`=10004);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/math.jpg',1,0 FROM `product` p WHERE p.`title`='市场营销学' AND p.`seller_id`=10004 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10006,101,'艺术概论','美院教材，九成新',12,38,2,1,1,0,380,25,'北校区', NOW() - INTERVAL 50 DAY - INTERVAL 0 HOUR, NOW() - INTERVAL 50 DAY - INTERVAL 0 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='艺术概论' AND `seller_id`=10006);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/nce.jpg',1,0 FROM `product` p WHERE p.`title`='艺术概论' AND p.`seller_id`=10006 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10002,101,'大学语文','普通教材，有少量笔记',7,32,3,1,1,0,201,8,'开元校区', NOW() - INTERVAL 28 DAY - INTERVAL 14 HOUR, NOW() - INTERVAL 28 DAY - INTERVAL 14 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='大学语文' AND `seller_id`=10002);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/nce.jpg',1,0 FROM `product` p WHERE p.`title`='大学语文' AND p.`seller_id`=10002 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10002,102,'六级真题 2025 版','只做了一套，其余空白',15,59,2,1,1,0,566,35,'景华校区', NOW() - INTERVAL 29 DAY - INTERVAL 12 HOUR, NOW() - INTERVAL 29 DAY - INTERVAL 12 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='六级真题 2025 版' AND `seller_id`=10002);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/cet4.jpg',1,0 FROM `product` p WHERE p.`title`='六级真题 2025 版' AND p.`seller_id`=10002 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10002,102,'考研英语（一）真题详解','阅读部分有笔记，附解析',18,69,3,1,1,0,84,3,'北校区', NOW() - INTERVAL 37 DAY - INTERVAL 0 HOUR, NOW() - INTERVAL 37 DAY - INTERVAL 0 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='考研英语（一）真题详解' AND `seller_id`=10002);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/vocab.jpg',1,0 FROM `product` p WHERE p.`title`='考研英语（一）真题详解' AND p.`seller_id`=10002 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10002,102,'托福官方指南','第六版，附光盘',30,149,2,1,1,0,245,12,'开元校区', NOW() - INTERVAL 44 DAY - INTERVAL 5 HOUR, NOW() - INTERVAL 44 DAY - INTERVAL 5 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='托福官方指南' AND `seller_id`=10002);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/ielts.jpg',1,0 FROM `product` p WHERE p.`title`='托福官方指南' AND p.`seller_id`=10002 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10004,102,'商务英语口语大全','外企面试用，九成新',16,45,2,1,1,0,224,10,'主校区', NOW() - INTERVAL 10 DAY - INTERVAL 11 HOUR, NOW() - INTERVAL 10 DAY - INTERVAL 11 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='商务英语口语大全' AND `seller_id`=10004);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/nce.jpg',1,0 FROM `product` p WHERE p.`title`='商务英语口语大全' AND p.`seller_id`=10004 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10002,102,'日语新标日初级 上下册','自学一学期，有少量笔记',28,78,3,1,1,0,548,42,'北校区', NOW() - INTERVAL 1 DAY - INTERVAL 23 HOUR, NOW() - INTERVAL 1 DAY - INTERVAL 23 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='日语新标日初级 上下册' AND `seller_id`=10002);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/ielts.jpg',1,0 FROM `product` p WHERE p.`title`='日语新标日初级 上下册' AND p.`seller_id`=10002 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10002,102,'英语语法新思维','初级+中级，无笔记',20,55,2,1,1,0,27,1,'北校区', NOW() - INTERVAL 48 DAY - INTERVAL 5 HOUR, NOW() - INTERVAL 48 DAY - INTERVAL 5 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='英语语法新思维' AND `seller_id`=10002);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/vocab.jpg',1,0 FROM `product` p WHERE p.`title`='英语语法新思维' AND p.`seller_id`=10002 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10005,102,'GRE 核心词汇考法精析','有标记，内容完整',25,88,3,1,1,0,518,20,'南校区', NOW() - INTERVAL 58 DAY - INTERVAL 18 HOUR, NOW() - INTERVAL 58 DAY - INTERVAL 18 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='GRE 核心词汇考法精析' AND `seller_id`=10005);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/vocab.jpg',1,0 FROM `product` p WHERE p.`title`='GRE 核心词汇考法精析' AND p.`seller_id`=10005 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10004,102,'英汉词典 双解版','厚本，有塑封保护',19,99,3,1,1,0,226,9,'景华校区', NOW() - INTERVAL 17 DAY - INTERVAL 4 HOUR, NOW() - INTERVAL 17 DAY - INTERVAL 4 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='英汉词典 双解版' AND `seller_id`=10004);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/ielts.jpg',1,0 FROM `product` p WHERE p.`title`='英汉词典 双解版' AND p.`seller_id`=10004 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10005,201,'MacBook Air M1 8+256','电池循环 180 次，外观无磕碰',3200,7999,2,1,1,0,140,14,'北校区', NOW() - INTERVAL 32 DAY - INTERVAL 14 HOUR, NOW() - INTERVAL 32 DAY - INTERVAL 14 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='MacBook Air M1 8+256' AND `seller_id`=10005);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/mba.jpg',1,0 FROM `product` p WHERE p.`title`='MacBook Air M1 8+256' AND p.`seller_id`=10005 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10010,201,'RedmiBook Pro 15','锐龙版，日常办公流畅',2600,5299,3,1,1,0,138,9,'景华校区', NOW() - INTERVAL 38 DAY - INTERVAL 3 HOUR, NOW() - INTERVAL 38 DAY - INTERVAL 3 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='RedmiBook Pro 15' AND `seller_id`=10010);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/xiaoxin.jpg',1,0 FROM `product` p WHERE p.`title`='RedmiBook Pro 15' AND p.`seller_id`=10010 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10010,201,'荣耀 MagicBook 14','九成新，带原装充电器',2400,4999,2,1,1,0,156,6,'景华校区', NOW() - INTERVAL 43 DAY - INTERVAL 8 HOUR, NOW() - INTERVAL 43 DAY - INTERVAL 8 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='荣耀 MagicBook 14' AND `seller_id`=10010);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/matebook.jpg',1,0 FROM `product` p WHERE p.`title`='荣耀 MagicBook 14' AND p.`seller_id`=10010 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10010,201,'华硕天选 3 游戏本','3060 显卡，玩游戏很稳',4300,7499,3,1,1,0,424,35,'景华校区', NOW() - INTERVAL 14 DAY - INTERVAL 13 HOUR, NOW() - INTERVAL 14 DAY - INTERVAL 13 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='华硕天选 3 游戏本' AND `seller_id`=10010);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/xiaoxin.jpg',1,0 FROM `product` p WHERE p.`title`='华硕天选 3 游戏本' AND p.`seller_id`=10010 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10001,201,'联想小新 14 锐龙版','学长毕业出，功能正常',2200,4599,3,1,1,0,261,17,'景华校区', NOW() - INTERVAL 5 DAY - INTERVAL 13 HOUR, NOW() - INTERVAL 5 DAY - INTERVAL 13 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='联想小新 14 锐龙版' AND `seller_id`=10001);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/xiaoxin.jpg',1,0 FROM `product` p WHERE p.`title`='联想小新 14 锐龙版' AND p.`seller_id`=10001 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10005,201,'MacBook Pro 14 M1Pro','16+512，视频剪辑用',7800,14999,2,1,1,0,573,22,'北校区', NOW() - INTERVAL 47 DAY - INTERVAL 21 HOUR, NOW() - INTERVAL 47 DAY - INTERVAL 21 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='MacBook Pro 14 M1Pro' AND `seller_id`=10005);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/macbook.jpg',1,0 FROM `product` p WHERE p.`title`='MacBook Pro 14 M1Pro' AND p.`seller_id`=10005 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10001,201,'惠普战 66 五代','办公本，键盘手感好',2100,4699,3,1,1,0,222,10,'北校区', NOW() - INTERVAL 14 DAY - INTERVAL 15 HOUR, NOW() - INTERVAL 14 DAY - INTERVAL 15 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='惠普战 66 五代' AND `seller_id`=10001);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/thinkpad.jpg',1,0 FROM `product` p WHERE p.`title`='惠普战 66 五代' AND p.`seller_id`=10001 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10010,201,'机械革命 蛟龙 7','有明显使用痕迹，性能正常',3500,6999,4,1,1,0,282,14,'景华校区', NOW() - INTERVAL 5 DAY - INTERVAL 18 HOUR, NOW() - INTERVAL 5 DAY - INTERVAL 18 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='机械革命 蛟龙 7' AND `seller_id`=10010);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/dell.jpg',1,0 FROM `product` p WHERE p.`title`='机械革命 蛟龙 7' AND p.`seller_id`=10010 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10001,202,'iPad 9 代 64G','自用一年，带保护壳',1100,2499,2,1,1,0,166,6,'北校区', NOW() - INTERVAL 56 DAY - INTERVAL 5 HOUR, NOW() - INTERVAL 56 DAY - INTERVAL 5 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='iPad 9 代 64G' AND `seller_id`=10001);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10010,202,'小米平板 5','看网课用，屏幕无划痕',800,1999,3,1,1,0,491,21,'南校区', NOW() - INTERVAL 14 DAY - INTERVAL 8 HOUR, NOW() - INTERVAL 14 DAY - INTERVAL 8 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='小米平板 5' AND `seller_id`=10010);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10010,202,'华为 MatePad 11','带手写笔，笔记多的话很方便',1200,2799,2,1,1,0,570,30,'南校区', NOW() - INTERVAL 23 DAY - INTERVAL 15 HOUR, NOW() - INTERVAL 23 DAY - INTERVAL 15 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='华为 MatePad 11' AND `seller_id`=10010);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10005,202,'iPad Air 4 256G','毕业出，带键盘保护壳',1900,4799,2,1,1,0,569,31,'开元校区', NOW() - INTERVAL 51 DAY - INTERVAL 11 HOUR, NOW() - INTERVAL 51 DAY - INTERVAL 11 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='iPad Air 4 256G' AND `seller_id`=10005);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10001,202,'荣耀平板 V8 Pro','电池健康，正常使用',750,2299,3,1,1,0,578,30,'景华校区', NOW() - INTERVAL 47 DAY - INTERVAL 6 HOUR, NOW() - INTERVAL 47 DAY - INTERVAL 6 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='荣耀平板 V8 Pro' AND `seller_id`=10001);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10004,202,'联想小新 Pad Pro','追剧用，外观良好',700,2199,3,1,1,0,341,22,'北校区', NOW() - INTERVAL 33 DAY - INTERVAL 6 HOUR, NOW() - INTERVAL 33 DAY - INTERVAL 6 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='联想小新 Pad Pro' AND `seller_id`=10004);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10006,203,'AirPods Pro 2','国行，有发票，电池正常',950,1899,2,1,1,0,552,22,'北校区', NOW() - INTERVAL 48 DAY - INTERVAL 13 HOUR, NOW() - INTERVAL 48 DAY - INTERVAL 13 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='AirPods Pro 2' AND `seller_id`=10006);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10006,203,'索尼 WH-1000XM4','降噪旗舰，耳垫有更换',800,2499,3,1,1,0,423,17,'主校区', NOW() - INTERVAL 53 DAY - INTERVAL 22 HOUR, NOW() - INTERVAL 53 DAY - INTERVAL 22 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='索尼 WH-1000XM4' AND `seller_id`=10006);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10010,203,'小米 Buds 4 Pro','带充电盒，几乎全新',280,999,2,1,1,0,531,37,'南校区', NOW() - INTERVAL 19 DAY - INTERVAL 9 HOUR, NOW() - INTERVAL 19 DAY - INTERVAL 9 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='小米 Buds 4 Pro' AND `seller_id`=10010);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10006,203,'漫步者 电脑音箱','桌面音响，宿舍用很合适',90,399,3,1,1,0,64,2,'南校区', NOW() - INTERVAL 53 DAY - INTERVAL 23 HOUR, NOW() - INTERVAL 53 DAY - INTERVAL 23 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='漫步者 电脑音箱' AND `seller_id`=10006);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10007,203,'JBL Flip 5 蓝牙音箱','户外用过几次，防水',260,799,3,1,1,0,353,35,'南校区', NOW() - INTERVAL 59 DAY - INTERVAL 2 HOUR, NOW() - INTERVAL 59 DAY - INTERVAL 2 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='JBL Flip 5 蓝牙音箱' AND `seller_id`=10007);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10006,203,' Marshall 入门耳机','有线耳机，线有轻微磨损',300,899,4,1,1,0,151,10,'主校区', NOW() - INTERVAL 1 DAY - INTERVAL 10 HOUR, NOW() - INTERVAL 1 DAY - INTERVAL 10 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`=' Marshall 入门耳机' AND `seller_id`=10006);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10008,301,'iPhone 15 128G 蓝色','国行在保，带原装盒',3800,5999,2,1,1,0,295,11,'开元校区', NOW() - INTERVAL 37 DAY - INTERVAL 13 HOUR, NOW() - INTERVAL 37 DAY - INTERVAL 13 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='iPhone 15 128G 蓝色' AND `seller_id`=10008);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/iphone15.jpg',1,0 FROM `product` p WHERE p.`title`='iPhone 15 128G 蓝色' AND p.`seller_id`=10008 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10008,301,'iPhone 14 Pro 256G','边角有轻微磕碰，屏幕完好',4200,8899,3,1,1,0,304,20,'北校区', NOW() - INTERVAL 13 DAY - INTERVAL 22 HOUR, NOW() - INTERVAL 13 DAY - INTERVAL 22 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='iPhone 14 Pro 256G' AND `seller_id`=10008);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/iphone14.jpg',1,0 FROM `product` p WHERE p.`title`='iPhone 14 Pro 256G' AND p.`seller_id`=10008 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10001,301,'iPhone 13 256G','电池效率 88%，功能正常',2700,6799,3,1,1,0,204,10,'南校区', NOW() - INTERVAL 26 DAY - INTERVAL 14 HOUR, NOW() - INTERVAL 26 DAY - INTERVAL 14 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='iPhone 13 256G' AND `seller_id`=10001);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/iphone13.jpg',1,0 FROM `product` p WHERE p.`title`='iPhone 13 256G' AND p.`seller_id`=10001 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10004,301,'iPhone 12 128G 白色','外观有划痕，价格实惠',1900,4799,4,1,1,0,31,1,'景华校区', NOW() - INTERVAL 16 DAY - INTERVAL 13 HOUR, NOW() - INTERVAL 16 DAY - INTERVAL 13 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='iPhone 12 128G 白色' AND `seller_id`=10004);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/iphone12.jpg',1,0 FROM `product` p WHERE p.`title`='iPhone 12 128G 白色' AND p.`seller_id`=10004 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10010,301,'iPhone 15 Pro 256G 原色','带 MagSafe 保护壳',5100,8499,2,1,1,0,71,4,'南校区', NOW() - INTERVAL 56 DAY - INTERVAL 4 HOUR, NOW() - INTERVAL 56 DAY - INTERVAL 4 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='iPhone 15 Pro 256G 原色' AND `seller_id`=10010);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/iphone15.jpg',1,0 FROM `product` p WHERE p.`title`='iPhone 15 Pro 256G 原色' AND p.`seller_id`=10010 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10009,301,'iPhone SE 3 128G','备用机，续航正常',1500,3399,3,1,1,0,346,15,'景华校区', NOW() - INTERVAL 17 DAY - INTERVAL 23 HOUR, NOW() - INTERVAL 17 DAY - INTERVAL 23 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='iPhone SE 3 128G' AND `seller_id`=10009);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/iphone12.jpg',1,0 FROM `product` p WHERE p.`title`='iPhone SE 3 128G' AND p.`seller_id`=10009 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10005,301,'iPhone 14 128G 星光色','毕业出，带钢化膜',3100,5399,2,1,1,0,420,18,'主校区', NOW() - INTERVAL 52 DAY - INTERVAL 1 HOUR, NOW() - INTERVAL 52 DAY - INTERVAL 1 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='iPhone 14 128G 星光色' AND `seller_id`=10005);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/iphone14.jpg',1,0 FROM `product` p WHERE p.`title`='iPhone 14 128G 星光色' AND p.`seller_id`=10005 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10010,301,'iPhone 13 mini 256G','小屏旗舰，喜欢轻便的来',2400,5999,3,1,1,0,475,39,'主校区', NOW() - INTERVAL 56 DAY - INTERVAL 12 HOUR, NOW() - INTERVAL 56 DAY - INTERVAL 12 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='iPhone 13 mini 256G' AND `seller_id`=10010);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/iphone13.jpg',1,0 FROM `product` p WHERE p.`title`='iPhone 13 mini 256G' AND p.`seller_id`=10010 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10010,302,'小米 14 12+256','国行在保，带原装壳膜',2300,4299,2,1,1,0,120,4,'南校区', NOW() - INTERVAL 31 DAY - INTERVAL 2 HOUR, NOW() - INTERVAL 31 DAY - INTERVAL 2 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='小米 14 12+256' AND `seller_id`=10010);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10001,302,'红米 K70 Pro','性能很足，游戏无压力',1500,3299,3,1,1,0,359,21,'北校区', NOW() - INTERVAL 11 DAY - INTERVAL 5 HOUR, NOW() - INTERVAL 11 DAY - INTERVAL 5 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='红米 K70 Pro' AND `seller_id`=10001);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10010,302,'华为 Mate 60','带碎屏险，自用半年',4200,5499,2,1,1,0,360,17,'开元校区', NOW() - INTERVAL 58 DAY - INTERVAL 6 HOUR, NOW() - INTERVAL 58 DAY - INTERVAL 6 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='华为 Mate 60' AND `seller_id`=10010);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10008,302,'一加 12 16+512','屏幕无划痕，续航好',2500,4299,3,1,1,0,327,21,'南校区', NOW() - INTERVAL 11 DAY - INTERVAL 0 HOUR, NOW() - INTERVAL 11 DAY - INTERVAL 0 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='一加 12 16+512' AND `seller_id`=10008);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10008,302,'vivo X100','拍照很出色，带保护壳',2700,3999,2,1,1,0,282,21,'主校区', NOW() - INTERVAL 4 DAY - INTERVAL 0 HOUR, NOW() - INTERVAL 4 DAY - INTERVAL 0 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='vivo X100' AND `seller_id`=10008);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10004,302,'荣耀 Magic 6','续航强，正常使用',2300,4399,3,1,1,0,276,11,'主校区', NOW() - INTERVAL 3 DAY - INTERVAL 18 HOUR, NOW() - INTERVAL 3 DAY - INTERVAL 18 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='荣耀 Magic 6' AND `seller_id`=10004);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10001,302,'iQOO Neo 9','游戏手机，散热好',1400,2799,3,1,1,0,491,44,'北校区', NOW() - INTERVAL 60 DAY - INTERVAL 1 HOUR, NOW() - INTERVAL 60 DAY - INTERVAL 1 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='iQOO Neo 9' AND `seller_id`=10001);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10005,302,'三星 S23 256G','小屏旗舰，港版双卡',1900,4699,3,1,1,0,332,33,'景华校区', NOW() - INTERVAL 6 DAY - INTERVAL 17 HOUR, NOW() - INTERVAL 6 DAY - INTERVAL 17 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='三星 S23 256G' AND `seller_id`=10005);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10009,401,'折叠床上小桌板','宿舍神器，可放笔记本',15,49,3,1,1,0,43,2,'北校区', NOW() - INTERVAL 5 DAY - INTERVAL 7 HOUR, NOW() - INTERVAL 5 DAY - INTERVAL 7 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='折叠床上小桌板' AND `seller_id`=10009);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/table.jpg',1,0 FROM `product` p WHERE p.`title`='折叠床上小桌板' AND p.`seller_id`=10009 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10009,401,'宿舍床帘 遮光款','两片式，带支架',25,79,3,1,1,0,26,1,'开元校区', NOW() - INTERVAL 20 DAY - INTERVAL 7 HOUR, NOW() - INTERVAL 20 DAY - INTERVAL 7 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='宿舍床帘 遮光款' AND `seller_id`=10009);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/curtain.jpg',1,0 FROM `product` p WHERE p.`title`='宿舍床帘 遮光款' AND p.`seller_id`=10009 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10009,401,'USB 桌面小风扇','三档风力，静音',8,29,3,1,1,0,98,8,'南校区', NOW() - INTERVAL 13 DAY - INTERVAL 2 HOUR, NOW() - INTERVAL 13 DAY - INTERVAL 2 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='USB 桌面小风扇' AND `seller_id`=10009);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/fan.jpg',1,0 FROM `product` p WHERE p.`title`='USB 桌面小风扇' AND p.`seller_id`=10009 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10004,401,'亚克力桌面收纳盒','三层抽屉式，九成新',10,39,2,1,1,0,400,23,'南校区', NOW() - INTERVAL 31 DAY - INTERVAL 6 HOUR, NOW() - INTERVAL 31 DAY - INTERVAL 6 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='亚克力桌面收纳盒' AND `seller_id`=10004);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/box.jpg',1,0 FROM `product` p WHERE p.`title`='亚克力桌面收纳盒' AND p.`seller_id`=10004 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10003,401,'公牛 插线板 3 位','带 USB 口，安全可靠',18,49,2,1,1,0,375,34,'景华校区', NOW() - INTERVAL 25 DAY - INTERVAL 22 HOUR, NOW() - INTERVAL 25 DAY - INTERVAL 22 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='公牛 插线板 3 位' AND `seller_id`=10003);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/socket.jpg',1,0 FROM `product` p WHERE p.`title`='公牛 插线板 3 位' AND p.`seller_id`=10003 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10007,401,'保温杯 500ml','保温效果好，有使用痕迹',12,59,3,1,1,0,282,11,'南校区', NOW() - INTERVAL 34 DAY - INTERVAL 1 HOUR, NOW() - INTERVAL 34 DAY - INTERVAL 1 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='保温杯 500ml' AND `seller_id`=10007);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/thermos.jpg',1,0 FROM `product` p WHERE p.`title`='保温杯 500ml' AND p.`seller_id`=10007 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10009,401,'宿舍小夜灯 触摸款','三档亮度，可夹可立',7,25,2,1,1,0,176,9,'景华校区', NOW() - INTERVAL 18 DAY - INTERVAL 21 HOUR, NOW() - INTERVAL 18 DAY - INTERVAL 21 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='宿舍小夜灯 触摸款' AND `seller_id`=10009);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/nightlight.jpg',1,0 FROM `product` p WHERE p.`title`='宿舍小夜灯 触摸款' AND p.`seller_id`=10009 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10009,401,'床头挂篮','上铺必备，放手机纸巾',9,29,3,1,1,0,572,33,'主校区', NOW() - INTERVAL 58 DAY - INTERVAL 6 HOUR, NOW() - INTERVAL 58 DAY - INTERVAL 6 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='床头挂篮' AND `seller_id`=10009);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/box.jpg',1,0 FROM `product` p WHERE p.`title`='床头挂篮' AND p.`seller_id`=10009 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10004,401,'折叠收纳箱 大号','搬家神器，可折叠',14,45,3,1,1,0,223,11,'主校区', NOW() - INTERVAL 57 DAY - INTERVAL 23 HOUR, NOW() - INTERVAL 57 DAY - INTERVAL 23 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='折叠收纳箱 大号' AND `seller_id`=10004);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/box.jpg',1,0 FROM `product` p WHERE p.`title`='折叠收纳箱 大号' AND p.`seller_id`=10004 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10009,401,'宿舍晾衣架 多夹','12 个夹子，九成新',8,32,2,1,1,0,440,40,'主校区', NOW() - INTERVAL 36 DAY - INTERVAL 18 HOUR, NOW() - INTERVAL 36 DAY - INTERVAL 18 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='宿舍晾衣架 多夹' AND `seller_id`=10009);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/curtain.jpg',1,0 FROM `product` p WHERE p.`title`='宿舍晾衣架 多夹' AND p.`seller_id`=10009 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10009,401,'遮光眼罩 + 耳塞','午睡神器，全新未拆',6,19,2,1,1,0,301,17,'景华校区', NOW() - INTERVAL 15 DAY - INTERVAL 5 HOUR, NOW() - INTERVAL 15 DAY - INTERVAL 5 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='遮光眼罩 + 耳塞' AND `seller_id`=10009);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/nightlight.jpg',1,0 FROM `product` p WHERE p.`title`='遮光眼罩 + 耳塞' AND p.`seller_id`=10009 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10004,401,'加绒地垫 50x80','宿舍床边用，已清洗',16,59,3,1,1,0,551,50,'主校区', NOW() - INTERVAL 15 DAY - INTERVAL 1 HOUR, NOW() - INTERVAL 15 DAY - INTERVAL 1 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='加绒地垫 50x80' AND `seller_id`=10004);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/curtain.jpg',1,0 FROM `product` p WHERE p.`title`='加绒地垫 50x80' AND p.`seller_id`=10004 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10003,401,'电热水壶 800ml','烧水很快，除垢后使用',22,79,3,1,1,0,179,8,'南校区', NOW() - INTERVAL 53 DAY - INTERVAL 16 HOUR, NOW() - INTERVAL 53 DAY - INTERVAL 16 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='电热水壶 800ml' AND `seller_id`=10003);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/thermos.jpg',1,0 FROM `product` p WHERE p.`title`='电热水壶 800ml' AND p.`seller_id`=10003 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10009,401,'迷你垃圾桶 带盖','按压式，干净',5,19,2,1,1,0,164,16,'南校区', NOW() - INTERVAL 33 DAY - INTERVAL 18 HOUR, NOW() - INTERVAL 33 DAY - INTERVAL 18 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='迷你垃圾桶 带盖' AND `seller_id`=10009);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/box.jpg',1,0 FROM `product` p WHERE p.`title`='迷你垃圾桶 带盖' AND p.`seller_id`=10009 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10009,401,'粘钩套装 20 个','全新未拆封',4,15,1,1,1,0,396,22,'主校区', NOW() - INTERVAL 29 DAY - INTERVAL 23 HOUR, NOW() - INTERVAL 29 DAY - INTERVAL 23 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='粘钩套装 20 个' AND `seller_id`=10009);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/socket.jpg',1,0 FROM `product` p WHERE p.`title`='粘钩套装 20 个' AND p.`seller_id`=10009 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10004,401,'折叠洗衣篮','可折叠收纳，使用半年',11,39,3,1,1,0,447,31,'主校区', NOW() - INTERVAL 9 DAY - INTERVAL 19 HOUR, NOW() - INTERVAL 9 DAY - INTERVAL 19 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='折叠洗衣篮' AND `seller_id`=10004);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/box.jpg',1,0 FROM `product` p WHERE p.`title`='折叠洗衣篮' AND p.`seller_id`=10004 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10009,402,'瑜伽垫 加厚 8mm','已清洗，防滑纹完好',25,89,3,1,1,0,395,18,'北校区', NOW() - INTERVAL 32 DAY - INTERVAL 11 HOUR, NOW() - INTERVAL 32 DAY - INTERVAL 11 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='瑜伽垫 加厚 8mm' AND `seller_id`=10009);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10007,402,'跳绳 计数款','体育课用了一学期',10,39,2,1,1,0,44,1,'开元校区', NOW() - INTERVAL 52 DAY - INTERVAL 11 HOUR, NOW() - INTERVAL 52 DAY - INTERVAL 11 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='跳绳 计数款' AND `seller_id`=10007);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10007,402,'露营折叠椅','带收纳袋，户外用过两次',35,119,3,1,1,0,290,12,'北校区', NOW() - INTERVAL 44 DAY - INTERVAL 8 HOUR, NOW() - INTERVAL 44 DAY - INTERVAL 8 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='露营折叠椅' AND `seller_id`=10007);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10007,402,'运动水壶 1L','已清洗，无异味',15,59,3,1,1,0,582,48,'景华校区', NOW() - INTERVAL 5 DAY - INTERVAL 6 HOUR, NOW() - INTERVAL 5 DAY - INTERVAL 6 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='运动水壶 1L' AND `seller_id`=10007);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10010,404,'哑铃 5kg 单只','包胶哑铃，自提',30,99,3,1,1,0,47,3,'开元校区', NOW() - INTERVAL 60 DAY - INTERVAL 14 HOUR, NOW() - INTERVAL 60 DAY - INTERVAL 14 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='哑铃 5kg 单只' AND `seller_id`=10010);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10007,402,'跑步鞋 42 码','穿过十次左右，已清洗',50,399,3,1,1,0,305,12,'景华校区', NOW() - INTERVAL 24 DAY - INTERVAL 23 HOUR, NOW() - INTERVAL 24 DAY - INTERVAL 23 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='跑步鞋 42 码' AND `seller_id`=10007);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10009,402,'泳镜 + 泳帽','只用过两次，防雾完好',18,69,2,1,1,0,43,2,'主校区', NOW() - INTERVAL 40 DAY - INTERVAL 17 HOUR, NOW() - INTERVAL 40 DAY - INTERVAL 17 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='泳镜 + 泳帽' AND `seller_id`=10009);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10005,103,'考研政治全家桶','肖秀荣系列，刷过一遍',30,129,3,1,1,0,56,2,'主校区', NOW() - INTERVAL 11 DAY - INTERVAL 13 HOUR, NOW() - INTERVAL 11 DAY - INTERVAL 13 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='考研政治全家桶' AND `seller_id`=10005);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/math.jpg',1,0 FROM `product` p WHERE p.`title`='考研政治全家桶' AND p.`seller_id`=10005 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10001,103,'软考 软件设计师教程','最新版，无笔记',25,89,2,1,1,0,254,15,'开元校区', NOW() - INTERVAL 40 DAY - INTERVAL 19 HOUR, NOW() - INTERVAL 40 DAY - INTERVAL 19 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='软考 软件设计师教程' AND `seller_id`=10001);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/c.jpg',1,0 FROM `product` p WHERE p.`title`='软考 软件设计师教程' AND p.`seller_id`=10001 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10002,103,'普通话水平测试教材','附真题，有少量笔记',8,35,3,1,1,0,259,13,'开元校区', NOW() - INTERVAL 13 DAY - INTERVAL 4 HOUR, NOW() - INTERVAL 13 DAY - INTERVAL 4 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='普通话水平测试教材' AND `seller_id`=10002);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/nce.jpg',1,0 FROM `product` p WHERE p.`title`='普通话水平测试教材' AND p.`seller_id`=10002 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10007,103,'教师资格证 中学数学','教材+真题，重点有标记',20,98,3,1,1,0,422,21,'景华校区', NOW() - INTERVAL 33 DAY - INTERVAL 4 HOUR, NOW() - INTERVAL 33 DAY - INTERVAL 4 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='教师资格证 中学数学' AND `seller_id`=10007);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/math2.jpg',1,0 FROM `product` p WHERE p.`title`='教师资格证 中学数学' AND p.`seller_id`=10007 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10004,103,'CFA 一级 Notes','英文原版，五本全',60,299,3,1,1,0,244,17,'主校区', NOW() - INTERVAL 29 DAY - INTERVAL 10 HOUR, NOW() - INTERVAL 29 DAY - INTERVAL 10 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='CFA 一级 Notes' AND `seller_id`=10004);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/math.jpg',1,0 FROM `product` p WHERE p.`title`='CFA 一级 Notes' AND p.`seller_id`=10004 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10006,104,'三体 全三册','精装版，只看了一遍',35,93,2,1,1,0,190,7,'开元校区', NOW() - INTERVAL 56 DAY - INTERVAL 4 HOUR, NOW() - INTERVAL 56 DAY - INTERVAL 4 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='三体 全三册' AND `seller_id`=10006);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/nce.jpg',1,0 FROM `product` p WHERE p.`title`='三体 全三册' AND p.`seller_id`=10006 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10002,104,'百年孤独','南海出版公司，九成新',12,39,2,1,1,0,75,3,'开元校区', NOW() - INTERVAL 38 DAY - INTERVAL 21 HOUR, NOW() - INTERVAL 38 DAY - INTERVAL 21 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='百年孤独' AND `seller_id`=10002);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/nce.jpg',1,0 FROM `product` p WHERE p.`title`='百年孤独' AND p.`seller_id`=10002 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10009,104,'《读者》合订本 12 本','2025 年全年，可拆售',18,60,3,1,1,0,215,8,'主校区', NOW() - INTERVAL 57 DAY - INTERVAL 23 HOUR, NOW() - INTERVAL 57 DAY - INTERVAL 23 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='《读者》合订本 12 本' AND `seller_id`=10009);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/nce.jpg',1,0 FROM `product` p WHERE p.`title`='《读者》合订本 12 本' AND p.`seller_id`=10009 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10004,104,'东野圭吾 白夜行','无笔记无划线',10,39,2,1,1,0,111,4,'主校区', NOW() - INTERVAL 13 DAY - INTERVAL 13 HOUR, NOW() - INTERVAL 13 DAY - INTERVAL 13 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='东野圭吾 白夜行' AND `seller_id`=10004);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/nce.jpg',1,0 FROM `product` p WHERE p.`title`='东野圭吾 白夜行' AND p.`seller_id`=10004 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10009,403,'得力文具套装','全新未拆，笔+尺+胶带',15,59,1,1,1,0,314,18,'南校区', NOW() - INTERVAL 33 DAY - INTERVAL 16 HOUR, NOW() - INTERVAL 33 DAY - INTERVAL 16 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='得力文具套装' AND `seller_id`=10009);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/box.jpg',1,0 FROM `product` p WHERE p.`title`='得力文具套装' AND p.`seller_id`=10009 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10002,403,'百乐 P500 中性笔 5 支','黑色 0.5，全新',22,50,1,1,1,0,572,27,'南校区', NOW() - INTERVAL 8 DAY - INTERVAL 22 HOUR, NOW() - INTERVAL 8 DAY - INTERVAL 22 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='百乐 P500 中性笔 5 支' AND `seller_id`=10002);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/box.jpg',1,0 FROM `product` p WHERE p.`title`='百乐 P500 中性笔 5 支' AND p.`seller_id`=10002 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10004,403,'A4 文件收纳架','三层桌面文件架',8,29,3,1,1,0,399,22,'景华校区', NOW() - INTERVAL 16 DAY - INTERVAL 5 HOUR, NOW() - INTERVAL 16 DAY - INTERVAL 5 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='A4 文件收纳架' AND `seller_id`=10004);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/box.jpg',1,0 FROM `product` p WHERE p.`title`='A4 文件收纳架' AND p.`seller_id`=10004 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10009,403,'台式订书机 + 订书钉','得力牌，正常使用',7,25,3,1,1,0,137,6,'南校区', NOW() - INTERVAL 38 DAY - INTERVAL 17 HOUR, NOW() - INTERVAL 38 DAY - INTERVAL 17 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='台式订书机 + 订书钉' AND `seller_id`=10009);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/box.jpg',1,0 FROM `product` p WHERE p.`title`='台式订书机 + 订书钉' AND p.`seller_id`=10009 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10007,404,'可调节哑铃 2-20kg','一对，包胶无破损，自提',120,399,3,1,1,0,132,5,'北校区', NOW() - INTERVAL 49 DAY - INTERVAL 4 HOUR, NOW() - INTERVAL 49 DAY - INTERVAL 4 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='可调节哑铃 2-20kg' AND `seller_id`=10007);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10009,404,'瑜伽球 65cm','带打气筒，无漏气',15,69,3,1,1,0,41,4,'开元校区', NOW() - INTERVAL 29 DAY - INTERVAL 8 HOUR, NOW() - INTERVAL 29 DAY - INTERVAL 8 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='瑜伽球 65cm' AND `seller_id`=10009);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10007,404,'弹力带套装 5 条','不同阻力，带收纳袋',12,49,2,1,1,0,309,30,'南校区', NOW() - INTERVAL 56 DAY - INTERVAL 21 HOUR, NOW() - INTERVAL 56 DAY - INTERVAL 21 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='弹力带套装 5 条' AND `seller_id`=10007);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10007,404,'俯卧撑支架','海绵握把完好',10,39,3,1,1,0,421,38,'景华校区', NOW() - INTERVAL 36 DAY - INTERVAL 9 HOUR, NOW() - INTERVAL 36 DAY - INTERVAL 9 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='俯卧撑支架' AND `seller_id`=10007);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10007,405,'羽毛球拍 2 支','入门级，含球拍包',60,199,3,1,1,0,186,14,'北校区', NOW() - INTERVAL 42 DAY - INTERVAL 18 HOUR, NOW() - INTERVAL 42 DAY - INTERVAL 18 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='羽毛球拍 2 支' AND `seller_id`=10007);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10007,405,'篮球 7 号 室内外','手感好，气密正常',45,129,3,1,1,0,216,9,'主校区', NOW() - INTERVAL 39 DAY - INTERVAL 13 HOUR, NOW() - INTERVAL 39 DAY - INTERVAL 13 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='篮球 7 号 室内外' AND `seller_id`=10007);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10009,405,'排球 5 号 软式','体育课用过，气密正常',20,59,3,1,1,0,496,49,'开元校区', NOW() - INTERVAL 38 DAY - INTERVAL 11 HOUR, NOW() - INTERVAL 38 DAY - INTERVAL 11 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='排球 5 号 软式' AND `seller_id`=10009);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10007,405,'乒乓球拍 直拍','双面反胶，带拍套',20,79,3,1,1,0,311,31,'景华校区', NOW() - INTERVAL 26 DAY - INTERVAL 9 HOUR, NOW() - INTERVAL 26 DAY - INTERVAL 9 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='乒乓球拍 直拍' AND `seller_id`=10007);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10001,204,'罗技 K380 键盘','白色，带两节电池',110,279,2,1,1,0,87,4,'开元校区', NOW() - INTERVAL 39 DAY - INTERVAL 19 HOUR, NOW() - INTERVAL 39 DAY - INTERVAL 19 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='罗技 K380 键盘' AND `seller_id`=10001);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10010,204,'雷蛇 游戏鼠标','有线，手感良好',120,299,3,1,1,0,384,24,'主校区', NOW() - INTERVAL 30 DAY - INTERVAL 23 HOUR, NOW() - INTERVAL 30 DAY - INTERVAL 23 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='雷蛇 游戏鼠标' AND `seller_id`=10010);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10010,204,'机械键盘 87 键 红轴','宿舍用，带拔键器',180,399,3,1,1,0,252,12,'景华校区', NOW() - INTERVAL 31 DAY - INTERVAL 1 HOUR, NOW() - INTERVAL 31 DAY - INTERVAL 1 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='机械键盘 87 键 红轴' AND `seller_id`=10010);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10005,204,'罗技 M330 无线鼠标','静音款，带接收器',45,129,3,1,1,0,230,19,'景华校区', NOW() - INTERVAL 30 DAY - INTERVAL 6 HOUR, NOW() - INTERVAL 30 DAY - INTERVAL 6 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='罗技 M330 无线鼠标' AND `seller_id`=10005);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10008,205,'Anker 20W 快充头','Type-C 口，支持苹果快充',45,79,2,1,1,0,213,19,'主校区', NOW() - INTERVAL 53 DAY - INTERVAL 22 HOUR, NOW() - INTERVAL 53 DAY - INTERVAL 22 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='Anker 20W 快充头' AND `seller_id`=10008);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/socket.jpg',1,0 FROM `product` p WHERE p.`title`='Anker 20W 快充头' AND p.`seller_id`=10008 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10008,205,'苹果 20W 原装充电器','有发票，带原装线',80,149,2,1,1,0,61,3,'北校区', NOW() - INTERVAL 42 DAY - INTERVAL 19 HOUR, NOW() - INTERVAL 42 DAY - INTERVAL 19 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='苹果 20W 原装充电器' AND `seller_id`=10008);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/socket.jpg',1,0 FROM `product` p WHERE p.`title`='苹果 20W 原装充电器' AND p.`seller_id`=10008 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10009,205,'10000mAh 充电宝','带数显，电池健康',40,99,3,1,1,0,23,1,'开元校区', NOW() - INTERVAL 21 DAY - INTERVAL 5 HOUR, NOW() - INTERVAL 21 DAY - INTERVAL 5 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='10000mAh 充电宝' AND `seller_id`=10009);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/socket.jpg',1,0 FROM `product` p WHERE p.`title`='10000mAh 充电宝' AND p.`seller_id`=10009 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10009,205,'数据线三合一 1.5m','全新未拆',8,29,1,1,1,0,455,35,'景华校区', NOW() - INTERVAL 30 DAY - INTERVAL 17 HOUR, NOW() - INTERVAL 30 DAY - INTERVAL 17 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='数据线三合一 1.5m' AND `seller_id`=10009);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/socket.jpg',1,0 FROM `product` p WHERE p.`title`='数据线三合一 1.5m' AND p.`seller_id`=10009 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10009,501,'桌面小盆栽 多肉 3 盆','带陶瓷盆，很好养',9,39,2,1,1,0,586,36,'南校区', NOW() - INTERVAL 53 DAY - INTERVAL 17 HOUR, NOW() - INTERVAL 53 DAY - INTERVAL 17 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='桌面小盆栽 多肉 3 盆' AND `seller_id`=10009);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/box.jpg',1,0 FROM `product` p WHERE p.`title`='桌面小盆栽 多肉 3 盆' AND p.`seller_id`=10009 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10009,501,'迷你电煮锅 1.2L','宿舍煮面用，已深度清洗',35,99,3,1,1,0,26,1,'北校区', NOW() - INTERVAL 48 DAY - INTERVAL 10 HOUR, NOW() - INTERVAL 48 DAY - INTERVAL 10 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='迷你电煮锅 1.2L' AND `seller_id`=10009);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/thermos.jpg',1,0 FROM `product` p WHERE p.`title`='迷你电煮锅 1.2L' AND p.`seller_id`=10009 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10004,501,'折叠伞 自动','黑胶防晒，九成新',12,49,2,1,1,0,552,39,'南校区', NOW() - INTERVAL 45 DAY - INTERVAL 9 HOUR, NOW() - INTERVAL 45 DAY - INTERVAL 9 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='折叠伞 自动' AND `seller_id`=10004);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/box.jpg',1,0 FROM `product` p WHERE p.`title`='折叠伞 自动' AND p.`seller_id`=10004 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);
INSERT INTO `product` (`seller_id`,`category_id`,`title`,`description`,`price`,`original_price`,`condition`,`status`,`freight_type`,`freight_amount`,`view_count`,`favorite_count`,`location`,`created_at`,`updated_at`) SELECT 10006,501,'吉他架 落地式','适配 41 寸，稳固',20,69,3,1,1,0,172,11,'主校区', NOW() - INTERVAL 12 DAY - INTERVAL 5 HOUR, NOW() - INTERVAL 12 DAY - INTERVAL 5 HOUR FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `product` WHERE `title`='吉他架 落地式' AND `seller_id`=10006);
INSERT INTO `product_image` (`product_id`,`url`,`is_cover`,`sort_order`) SELECT p.id,'/files/demo/box.jpg',1,0 FROM `product` p WHERE p.`title`='吉他架 落地式' AND p.`seller_id`=10006 AND NOT EXISTS (SELECT 1 FROM `product_image` pi WHERE pi.`product_id`=p.id);

-- 4. 公告
INSERT INTO `announcement` (`title`,`content`,`type`,`status`,`pinned`,`is_force`,`min_seconds`,`scroll`,`show_on_publish`,`created_by`,`created_at`,`updated_at`) SELECT '新年焕新 · 领券立减','新年焕新季开始啦！

1. 新人专享满 10 减 3，所有用户可领；
2. 数码类商品满 500 减 50，换机更划算；
3. 书籍类 9 折券，期末复习资料随便挑。

优惠券有效期至 2027 年 3 月 1 日，数量有限，先到先得。',1,1,1,0,0,1,0,4, NOW() - INTERVAL 13 DAY, NOW() - INTERVAL 13 DAY FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `announcement` WHERE `title`='新年焕新 · 领券立减');
INSERT INTO `announcement` (`title`,`content`,`type`,`status`,`pinned`,`is_force`,`min_seconds`,`scroll`,`show_on_publish`,`created_by`,`created_at`,`updated_at`) SELECT '期末教材回收计划','期末将至，闲置教材不要扔！

把用过的教材发布到青禾集市，标注课程名称和成色，学弟学妹可以直接搜索到。书籍类商品可用 9 折券购买。',3,1,0,0,0,1,0,4, NOW() - INTERVAL 26 DAY, NOW() - INTERVAL 26 DAY FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `announcement` WHERE `title`='期末教材回收计划');
INSERT INTO `announcement` (`title`,`content`,`type`,`status`,`pinned`,`is_force`,`min_seconds`,`scroll`,`show_on_publish`,`created_by`,`created_at`,`updated_at`) SELECT '寒假快递与发货时效说明','寒假期间（1 月 10 日至 2 月 20 日）快递时效可能延长，建议：

1. 卖家在付款后 24 小时内发货；
2. 超过 10 分钟未发货的订单，系统会自动发货；
3. 收到商品后请及时确认收货。',3,1,0,0,0,1,0,4, NOW() - INTERVAL 30 DAY, NOW() - INTERVAL 30 DAY FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `announcement` WHERE `title`='寒假快递与发货时效说明');
INSERT INTO `announcement` (`title`,`content`,`type`,`status`,`pinned`,`is_force`,`min_seconds`,`scroll`,`show_on_publish`,`created_by`,`created_at`,`updated_at`) SELECT '关于规范数码类商品发布的说明','为保障交易安全，发布数码类商品请注意：

1. 如实描述成色、电池效率、维修历史；
2. 标注是否在保、有无发票；
3. 请勿发布来源不明的设备。

一经发现违规，商品将被下架。',2,1,0,0,0,0,1,4, NOW() - INTERVAL 1 DAY, NOW() - INTERVAL 1 DAY FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `announcement` WHERE `title`='关于规范数码类商品发布的说明');
INSERT INTO `announcement` (`title`,`content`,`type`,`status`,`pinned`,`is_force`,`min_seconds`,`scroll`,`show_on_publish`,`created_by`,`created_at`,`updated_at`) SELECT '校园自提点开放时间','各校区自提点开放时间：

工作日 10:00 – 20:00
周末 12:00 – 18:00

地址：各校区学生服务中心一楼。选择「自提」的交易请提前在站内信约定时间。',3,1,0,0,0,1,0,4, NOW() - INTERVAL 27 DAY, NOW() - INTERVAL 27 DAY FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `announcement` WHERE `title`='校园自提点开放时间');

-- 5. 优惠券模板（有效期 2026-12-01 ~ 2027-03-01）
INSERT IGNORE INTO `coupon_template` (`id`,`name`,`type`,`discount_amount`,`min_amount`,`category_id`,`max_discount_amount`,`total_count`,`claimed_count`,`valid_start`,`valid_end`,`status`) VALUES (1,'新人专享满10减3',1,3,0,0,0,1000,0,'2026-12-01 00:00:00','2027-03-01 00:00:00',1);
INSERT IGNORE INTO `coupon_template` (`id`,`name`,`type`,`discount_amount`,`min_amount`,`category_id`,`max_discount_amount`,`total_count`,`claimed_count`,`valid_start`,`valid_end`,`status`) VALUES (2,'数码焕新满500减50',1,50,500,2,0,200,0,'2026-12-01 00:00:00','2027-03-01 00:00:00',1);
INSERT IGNORE INTO `coupon_template` (`id`,`name`,`type`,`discount_amount`,`min_amount`,`category_id`,`max_discount_amount`,`total_count`,`claimed_count`,`valid_start`,`valid_end`,`status`) VALUES (3,'书籍9折券',2,0.9,0,1,20,300,0,'2026-12-01 00:00:00','2027-03-01 00:00:00',1);
INSERT IGNORE INTO `coupon_template` (`id`,`name`,`type`,`discount_amount`,`min_amount`,`category_id`,`max_discount_amount`,`total_count`,`claimed_count`,`valid_start`,`valid_end`,`status`) VALUES (4,'满30减5通用券',1,5,30,0,0,500,0,'2026-12-01 00:00:00','2027-03-01 00:00:00',1);

-- 6. 用户已领取的券
INSERT INTO `user_coupon` (`coupon_id`,`user_id`,`status`,`discount_amount`,`receive_time`,`expire_time`) SELECT 1,1,0,(SELECT `discount_amount` FROM `coupon_template` WHERE `id`=1), NOW() - INTERVAL 2 DAY, '2027-03-01 00:00:00' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `user_coupon` WHERE `coupon_id`=1 AND `user_id`=1);
INSERT INTO `user_coupon` (`coupon_id`,`user_id`,`status`,`discount_amount`,`receive_time`,`expire_time`) SELECT 1,2,0,(SELECT `discount_amount` FROM `coupon_template` WHERE `id`=1), NOW() - INTERVAL 2 DAY, '2027-03-01 00:00:00' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `user_coupon` WHERE `coupon_id`=1 AND `user_id`=2);
INSERT INTO `user_coupon` (`coupon_id`,`user_id`,`status`,`discount_amount`,`receive_time`,`expire_time`) SELECT 1,5,0,(SELECT `discount_amount` FROM `coupon_template` WHERE `id`=1), NOW() - INTERVAL 8 DAY, '2027-03-01 00:00:00' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `user_coupon` WHERE `coupon_id`=1 AND `user_id`=5);
INSERT INTO `user_coupon` (`coupon_id`,`user_id`,`status`,`discount_amount`,`receive_time`,`expire_time`) SELECT 1,7,0,(SELECT `discount_amount` FROM `coupon_template` WHERE `id`=1), NOW() - INTERVAL 6 DAY, '2027-03-01 00:00:00' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `user_coupon` WHERE `coupon_id`=1 AND `user_id`=7);
INSERT INTO `user_coupon` (`coupon_id`,`user_id`,`status`,`discount_amount`,`receive_time`,`expire_time`) SELECT 1,10001,0,(SELECT `discount_amount` FROM `coupon_template` WHERE `id`=1), NOW() - INTERVAL 1 DAY, '2027-03-01 00:00:00' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `user_coupon` WHERE `coupon_id`=1 AND `user_id`=10001);
INSERT INTO `user_coupon` (`coupon_id`,`user_id`,`status`,`discount_amount`,`receive_time`,`expire_time`) SELECT 1,10002,0,(SELECT `discount_amount` FROM `coupon_template` WHERE `id`=1), NOW() - INTERVAL 9 DAY, '2027-03-01 00:00:00' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `user_coupon` WHERE `coupon_id`=1 AND `user_id`=10002);
INSERT INTO `user_coupon` (`coupon_id`,`user_id`,`status`,`discount_amount`,`receive_time`,`expire_time`) SELECT 1,10004,0,(SELECT `discount_amount` FROM `coupon_template` WHERE `id`=1), NOW() - INTERVAL 6 DAY, '2027-03-01 00:00:00' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `user_coupon` WHERE `coupon_id`=1 AND `user_id`=10004);
INSERT INTO `user_coupon` (`coupon_id`,`user_id`,`status`,`discount_amount`,`receive_time`,`expire_time`) SELECT 1,10009,0,(SELECT `discount_amount` FROM `coupon_template` WHERE `id`=1), NOW() - INTERVAL 4 DAY, '2027-03-01 00:00:00' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `user_coupon` WHERE `coupon_id`=1 AND `user_id`=10009);
INSERT INTO `user_coupon` (`coupon_id`,`user_id`,`status`,`discount_amount`,`receive_time`,`expire_time`) SELECT 2,1,0,(SELECT `discount_amount` FROM `coupon_template` WHERE `id`=2), NOW() - INTERVAL 9 DAY, '2027-03-01 00:00:00' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `user_coupon` WHERE `coupon_id`=2 AND `user_id`=1);
INSERT INTO `user_coupon` (`coupon_id`,`user_id`,`status`,`discount_amount`,`receive_time`,`expire_time`) SELECT 2,6,0,(SELECT `discount_amount` FROM `coupon_template` WHERE `id`=2), NOW() - INTERVAL 9 DAY, '2027-03-01 00:00:00' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `user_coupon` WHERE `coupon_id`=2 AND `user_id`=6);
INSERT INTO `user_coupon` (`coupon_id`,`user_id`,`status`,`discount_amount`,`receive_time`,`expire_time`) SELECT 2,10005,0,(SELECT `discount_amount` FROM `coupon_template` WHERE `id`=2), NOW() - INTERVAL 5 DAY, '2027-03-01 00:00:00' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `user_coupon` WHERE `coupon_id`=2 AND `user_id`=10005);
INSERT INTO `user_coupon` (`coupon_id`,`user_id`,`status`,`discount_amount`,`receive_time`,`expire_time`) SELECT 2,10010,0,(SELECT `discount_amount` FROM `coupon_template` WHERE `id`=2), NOW() - INTERVAL 10 DAY, '2027-03-01 00:00:00' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `user_coupon` WHERE `coupon_id`=2 AND `user_id`=10010);
INSERT INTO `user_coupon` (`coupon_id`,`user_id`,`status`,`discount_amount`,`receive_time`,`expire_time`) SELECT 3,5,0,(SELECT `discount_amount` FROM `coupon_template` WHERE `id`=3), NOW() - INTERVAL 3 DAY, '2027-03-01 00:00:00' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `user_coupon` WHERE `coupon_id`=3 AND `user_id`=5);
INSERT INTO `user_coupon` (`coupon_id`,`user_id`,`status`,`discount_amount`,`receive_time`,`expire_time`) SELECT 3,10002,0,(SELECT `discount_amount` FROM `coupon_template` WHERE `id`=3), NOW() - INTERVAL 3 DAY, '2027-03-01 00:00:00' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `user_coupon` WHERE `coupon_id`=3 AND `user_id`=10002);
INSERT INTO `user_coupon` (`coupon_id`,`user_id`,`status`,`discount_amount`,`receive_time`,`expire_time`) SELECT 3,10003,0,(SELECT `discount_amount` FROM `coupon_template` WHERE `id`=3), NOW() - INTERVAL 6 DAY, '2027-03-01 00:00:00' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `user_coupon` WHERE `coupon_id`=3 AND `user_id`=10003);
INSERT INTO `user_coupon` (`coupon_id`,`user_id`,`status`,`discount_amount`,`receive_time`,`expire_time`) SELECT 3,10005,0,(SELECT `discount_amount` FROM `coupon_template` WHERE `id`=3), NOW() - INTERVAL 4 DAY, '2027-03-01 00:00:00' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `user_coupon` WHERE `coupon_id`=3 AND `user_id`=10005);
INSERT INTO `user_coupon` (`coupon_id`,`user_id`,`status`,`discount_amount`,`receive_time`,`expire_time`) SELECT 4,2,0,(SELECT `discount_amount` FROM `coupon_template` WHERE `id`=4), NOW() - INTERVAL 1 DAY, '2027-03-01 00:00:00' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `user_coupon` WHERE `coupon_id`=4 AND `user_id`=2);
INSERT INTO `user_coupon` (`coupon_id`,`user_id`,`status`,`discount_amount`,`receive_time`,`expire_time`) SELECT 4,6,0,(SELECT `discount_amount` FROM `coupon_template` WHERE `id`=4), NOW() - INTERVAL 2 DAY, '2027-03-01 00:00:00' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `user_coupon` WHERE `coupon_id`=4 AND `user_id`=6);
INSERT INTO `user_coupon` (`coupon_id`,`user_id`,`status`,`discount_amount`,`receive_time`,`expire_time`) SELECT 4,10004,0,(SELECT `discount_amount` FROM `coupon_template` WHERE `id`=4), NOW() - INTERVAL 5 DAY, '2027-03-01 00:00:00' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `user_coupon` WHERE `coupon_id`=4 AND `user_id`=10004);
INSERT INTO `user_coupon` (`coupon_id`,`user_id`,`status`,`discount_amount`,`receive_time`,`expire_time`) SELECT 4,10006,0,(SELECT `discount_amount` FROM `coupon_template` WHERE `id`=4), NOW() - INTERVAL 7 DAY, '2027-03-01 00:00:00' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `user_coupon` WHERE `coupon_id`=4 AND `user_id`=10006);
INSERT INTO `user_coupon` (`coupon_id`,`user_id`,`status`,`discount_amount`,`receive_time`,`expire_time`) SELECT 4,10008,0,(SELECT `discount_amount` FROM `coupon_template` WHERE `id`=4), NOW() - INTERVAL 1 DAY, '2027-03-01 00:00:00' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM `user_coupon` WHERE `coupon_id`=4 AND `user_id`=10008);
UPDATE `coupon_template` t SET `claimed_count` = (SELECT COUNT(*) FROM `user_coupon` uc WHERE uc.`coupon_id`=t.`id`);

-- 7. 活动弹窗（绑定优惠券，有效期跟随券）
INSERT IGNORE INTO `activity_popup` (`id`,`title`,`content`,`coupon_template_id`,`jump_type`,`jump_target`,`valid_start`,`valid_end`,`status`,`created_by`) VALUES (1,'新年焕新季','新年焕新，领券更划算！新人满 10 减 3、数码满 500 减 50、书籍 9 折，点击立即领取。',1,'coupon','1','2026-12-01 00:00:00','2027-03-01 00:00:00',1,4);
INSERT IGNORE INTO `activity_popup` (`id`,`title`,`content`,`coupon_template_id`,`jump_type`,`jump_target`,`valid_start`,`valid_end`,`status`,`created_by`) VALUES (2,'期末教材回收周','闲置教材别扔，发布到集市给学弟学妹。书籍类商品可用 9 折券购买。',3,'coupon','3','2026-12-01 00:00:00','2027-03-01 00:00:00',1,4);

-- 8. 收藏（用户 <-> 商品，随机制造 ~60 条；新商品按标题取 ID）
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 1,15, NOW() - INTERVAL 14 DAY FROM DUAL WHERE 15 IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=1 AND `product_id`=15);
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 1,(SELECT id FROM `product` WHERE `title`='折叠收纳箱 大号' LIMIT 1), NOW() - INTERVAL 18 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='折叠收纳箱 大号' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=1 AND `product_id`=(SELECT id FROM `product` WHERE `title`='折叠收纳箱 大号' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 1,(SELECT id FROM `product` WHERE `title`='罗技 K380 键盘' LIMIT 1), NOW() - INTERVAL 37 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='罗技 K380 键盘' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=1 AND `product_id`=(SELECT id FROM `product` WHERE `title`='罗技 K380 键盘' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 2,11, NOW() - INTERVAL 4 DAY FROM DUAL WHERE 11 IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=2 AND `product_id`=11);
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 2,(SELECT id FROM `product` WHERE `title`='三体 全三册' LIMIT 1), NOW() - INTERVAL 1 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='三体 全三册' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=2 AND `product_id`=(SELECT id FROM `product` WHERE `title`='三体 全三册' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 2,(SELECT id FROM `product` WHERE `title`='迷你垃圾桶 带盖' LIMIT 1), NOW() - INTERVAL 5 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='迷你垃圾桶 带盖' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=2 AND `product_id`=(SELECT id FROM `product` WHERE `title`='迷你垃圾桶 带盖' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 3,14, NOW() - INTERVAL 19 DAY FROM DUAL WHERE 14 IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=3 AND `product_id`=14);
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 3,(SELECT id FROM `product` WHERE `title`='宿舍晾衣架 多夹' LIMIT 1), NOW() - INTERVAL 6 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='宿舍晾衣架 多夹' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=3 AND `product_id`=(SELECT id FROM `product` WHERE `title`='宿舍晾衣架 多夹' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 3,(SELECT id FROM `product` WHERE `title`='索尼 WH-1000XM4' LIMIT 1), NOW() - INTERVAL 10 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='索尼 WH-1000XM4' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=3 AND `product_id`=(SELECT id FROM `product` WHERE `title`='索尼 WH-1000XM4' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 3,(SELECT id FROM `product` WHERE `title`='跳绳 计数款' LIMIT 1), NOW() - INTERVAL 24 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='跳绳 计数款' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=3 AND `product_id`=(SELECT id FROM `product` WHERE `title`='跳绳 计数款' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 5,(SELECT id FROM `product` WHERE `title`='A4 文件收纳架' LIMIT 1), NOW() - INTERVAL 17 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='A4 文件收纳架' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=5 AND `product_id`=(SELECT id FROM `product` WHERE `title`='A4 文件收纳架' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 5,(SELECT id FROM `product` WHERE `title`='宿舍晾衣架 多夹' LIMIT 1), NOW() - INTERVAL 21 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='宿舍晾衣架 多夹' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=5 AND `product_id`=(SELECT id FROM `product` WHERE `title`='宿舍晾衣架 多夹' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 5,(SELECT id FROM `product` WHERE `title`='小米 Buds 4 Pro' LIMIT 1), NOW() - INTERVAL 34 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='小米 Buds 4 Pro' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=5 AND `product_id`=(SELECT id FROM `product` WHERE `title`='小米 Buds 4 Pro' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 6,(SELECT id FROM `product` WHERE `title`='USB 桌面小风扇' LIMIT 1), NOW() - INTERVAL 27 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='USB 桌面小风扇' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=6 AND `product_id`=(SELECT id FROM `product` WHERE `title`='USB 桌面小风扇' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 6,(SELECT id FROM `product` WHERE `title`='华硕天选 3 游戏本' LIMIT 1), NOW() - INTERVAL 24 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='华硕天选 3 游戏本' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=6 AND `product_id`=(SELECT id FROM `product` WHERE `title`='华硕天选 3 游戏本' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 6,(SELECT id FROM `product` WHERE `title`='机械键盘 87 键 红轴' LIMIT 1), NOW() - INTERVAL 5 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='机械键盘 87 键 红轴' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=6 AND `product_id`=(SELECT id FROM `product` WHERE `title`='机械键盘 87 键 红轴' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 6,(SELECT id FROM `product` WHERE `title`='红米 K70 Pro' LIMIT 1), NOW() - INTERVAL 3 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='红米 K70 Pro' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=6 AND `product_id`=(SELECT id FROM `product` WHERE `title`='红米 K70 Pro' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 7,26, NOW() - INTERVAL 29 DAY FROM DUAL WHERE 26 IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=7 AND `product_id`=26);
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 7,(SELECT id FROM `product` WHERE `title`='小米 14 12+256' LIMIT 1), NOW() - INTERVAL 11 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='小米 14 12+256' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=7 AND `product_id`=(SELECT id FROM `product` WHERE `title`='小米 14 12+256' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 7,(SELECT id FROM `product` WHERE `title`='雷蛇 游戏鼠标' LIMIT 1), NOW() - INTERVAL 28 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='雷蛇 游戏鼠标' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=7 AND `product_id`=(SELECT id FROM `product` WHERE `title`='雷蛇 游戏鼠标' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 8,(SELECT id FROM `product` WHERE `title`='10000mAh 充电宝' LIMIT 1), NOW() - INTERVAL 36 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='10000mAh 充电宝' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=8 AND `product_id`=(SELECT id FROM `product` WHERE `title`='10000mAh 充电宝' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 8,(SELECT id FROM `product` WHERE `title`='iPhone 14 128G 星光色' LIMIT 1), NOW() - INTERVAL 1 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='iPhone 14 128G 星光色' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=8 AND `product_id`=(SELECT id FROM `product` WHERE `title`='iPhone 14 128G 星光色' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 8,(SELECT id FROM `product` WHERE `title`='市场营销学' LIMIT 1), NOW() - INTERVAL 33 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='市场营销学' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=8 AND `product_id`=(SELECT id FROM `product` WHERE `title`='市场营销学' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 8,(SELECT id FROM `product` WHERE `title`='篮球 7 号 室内外' LIMIT 1), NOW() - INTERVAL 7 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='篮球 7 号 室内外' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=8 AND `product_id`=(SELECT id FROM `product` WHERE `title`='篮球 7 号 室内外' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10001,24, NOW() - INTERVAL 12 DAY FROM DUAL WHERE 24 IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10001 AND `product_id`=24);
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10001,(SELECT id FROM `product` WHERE `title`='iPhone 12 128G 白色' LIMIT 1), NOW() - INTERVAL 40 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='iPhone 12 128G 白色' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10001 AND `product_id`=(SELECT id FROM `product` WHERE `title`='iPhone 12 128G 白色' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10001,(SELECT id FROM `product` WHERE `title`='华硕天选 3 游戏本' LIMIT 1), NOW() - INTERVAL 29 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='华硕天选 3 游戏本' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10001 AND `product_id`=(SELECT id FROM `product` WHERE `title`='华硕天选 3 游戏本' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10001,(SELECT id FROM `product` WHERE `title`='宿舍小夜灯 触摸款' LIMIT 1), NOW() - INTERVAL 2 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='宿舍小夜灯 触摸款' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10001 AND `product_id`=(SELECT id FROM `product` WHERE `title`='宿舍小夜灯 触摸款' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10001,(SELECT id FROM `product` WHERE `title`='联想小新 14 锐龙版' LIMIT 1), NOW() - INTERVAL 25 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='联想小新 14 锐龙版' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10001 AND `product_id`=(SELECT id FROM `product` WHERE `title`='联想小新 14 锐龙版' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10001,(SELECT id FROM `product` WHERE `title`='联想小新 Pad Pro' LIMIT 1), NOW() - INTERVAL 34 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='联想小新 Pad Pro' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10001 AND `product_id`=(SELECT id FROM `product` WHERE `title`='联想小新 Pad Pro' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10002,(SELECT id FROM `product` WHERE `title`='操作系统导论' LIMIT 1), NOW() - INTERVAL 32 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='操作系统导论' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10002 AND `product_id`=(SELECT id FROM `product` WHERE `title`='操作系统导论' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10003,21, NOW() - INTERVAL 24 DAY FROM DUAL WHERE 21 IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10003 AND `product_id`=21);
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10003,(SELECT id FROM `product` WHERE `title`='iPhone 14 Pro 256G' LIMIT 1), NOW() - INTERVAL 9 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='iPhone 14 Pro 256G' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10003 AND `product_id`=(SELECT id FROM `product` WHERE `title`='iPhone 14 Pro 256G' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10003,(SELECT id FROM `product` WHERE `title`='iPhone 15 128G 蓝色' LIMIT 1), NOW() - INTERVAL 9 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='iPhone 15 128G 蓝色' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10003 AND `product_id`=(SELECT id FROM `product` WHERE `title`='iPhone 15 128G 蓝色' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10003,(SELECT id FROM `product` WHERE `title`='教师资格证 中学数学' LIMIT 1), NOW() - INTERVAL 25 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='教师资格证 中学数学' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10003 AND `product_id`=(SELECT id FROM `product` WHERE `title`='教师资格证 中学数学' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10003,(SELECT id FROM `product` WHERE `title`='泳镜 + 泳帽' LIMIT 1), NOW() - INTERVAL 38 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='泳镜 + 泳帽' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10003 AND `product_id`=(SELECT id FROM `product` WHERE `title`='泳镜 + 泳帽' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10003,(SELECT id FROM `product` WHERE `title`='运动水壶 1L' LIMIT 1), NOW() - INTERVAL 18 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='运动水壶 1L' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10003 AND `product_id`=(SELECT id FROM `product` WHERE `title`='运动水壶 1L' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10005,14, NOW() - INTERVAL 37 DAY FROM DUAL WHERE 14 IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10005 AND `product_id`=14);
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10005,2, NOW() - INTERVAL 36 DAY FROM DUAL WHERE 2 IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10005 AND `product_id`=2);
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10005,(SELECT id FROM `product` WHERE `title`='MacBook Pro 14 M1Pro' LIMIT 1), NOW() - INTERVAL 14 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='MacBook Pro 14 M1Pro' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10005 AND `product_id`=(SELECT id FROM `product` WHERE `title`='MacBook Pro 14 M1Pro' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10006,28, NOW() - INTERVAL 30 DAY FROM DUAL WHERE 28 IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10006 AND `product_id`=28);
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10006,(SELECT id FROM `product` WHERE `title`='东野圭吾 白夜行' LIMIT 1), NOW() - INTERVAL 30 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='东野圭吾 白夜行' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10006 AND `product_id`=(SELECT id FROM `product` WHERE `title`='东野圭吾 白夜行' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10006,(SELECT id FROM `product` WHERE `title`='吉他架 落地式' LIMIT 1), NOW() - INTERVAL 21 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='吉他架 落地式' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10006 AND `product_id`=(SELECT id FROM `product` WHERE `title`='吉他架 落地式' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10006,(SELECT id FROM `product` WHERE `title`='机械键盘 87 键 红轴' LIMIT 1), NOW() - INTERVAL 26 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='机械键盘 87 键 红轴' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10006 AND `product_id`=(SELECT id FROM `product` WHERE `title`='机械键盘 87 键 红轴' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10007,25, NOW() - INTERVAL 13 DAY FROM DUAL WHERE 25 IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10007 AND `product_id`=25);
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10007,(SELECT id FROM `product` WHERE `title`='iPad Air 4 256G' LIMIT 1), NOW() - INTERVAL 37 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='iPad Air 4 256G' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10007 AND `product_id`=(SELECT id FROM `product` WHERE `title`='iPad Air 4 256G' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10007,(SELECT id FROM `product` WHERE `title`='一加 12 16+512' LIMIT 1), NOW() - INTERVAL 4 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='一加 12 16+512' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10007 AND `product_id`=(SELECT id FROM `product` WHERE `title`='一加 12 16+512' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10007,(SELECT id FROM `product` WHERE `title`='华为 Mate 60' LIMIT 1), NOW() - INTERVAL 31 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='华为 Mate 60' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10007 AND `product_id`=(SELECT id FROM `product` WHERE `title`='华为 Mate 60' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10007,(SELECT id FROM `product` WHERE `title`='可调节哑铃 2-20kg' LIMIT 1), NOW() - INTERVAL 25 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='可调节哑铃 2-20kg' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10007 AND `product_id`=(SELECT id FROM `product` WHERE `title`='可调节哑铃 2-20kg' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10007,(SELECT id FROM `product` WHERE `title`='机械设计基础' LIMIT 1), NOW() - INTERVAL 19 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='机械设计基础' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10007 AND `product_id`=(SELECT id FROM `product` WHERE `title`='机械设计基础' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10008,29, NOW() - INTERVAL 32 DAY FROM DUAL WHERE 29 IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10008 AND `product_id`=29);
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10008,30, NOW() - INTERVAL 17 DAY FROM DUAL WHERE 30 IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10008 AND `product_id`=30);
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10008,4, NOW() - INTERVAL 19 DAY FROM DUAL WHERE 4 IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10008 AND `product_id`=4);
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10008,(SELECT id FROM `product` WHERE `title`='iPhone 15 128G 蓝色' LIMIT 1), NOW() - INTERVAL 21 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='iPhone 15 128G 蓝色' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10008 AND `product_id`=(SELECT id FROM `product` WHERE `title`='iPhone 15 128G 蓝色' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10008,(SELECT id FROM `product` WHERE `title`='华为 MatePad 11' LIMIT 1), NOW() - INTERVAL 7 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='华为 MatePad 11' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10008 AND `product_id`=(SELECT id FROM `product` WHERE `title`='华为 MatePad 11' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10008,(SELECT id FROM `product` WHERE `title`='操作系统导论' LIMIT 1), NOW() - INTERVAL 14 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='操作系统导论' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10008 AND `product_id`=(SELECT id FROM `product` WHERE `title`='操作系统导论' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10009,(SELECT id FROM `product` WHERE `title`='iPhone 14 128G 星光色' LIMIT 1), NOW() - INTERVAL 1 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='iPhone 14 128G 星光色' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10009 AND `product_id`=(SELECT id FROM `product` WHERE `title`='iPhone 14 128G 星光色' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10009,(SELECT id FROM `product` WHERE `title`='日语新标日初级 上下册' LIMIT 1), NOW() - INTERVAL 2 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='日语新标日初级 上下册' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10009 AND `product_id`=(SELECT id FROM `product` WHERE `title`='日语新标日初级 上下册' LIMIT 1));
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10010,7, NOW() - INTERVAL 38 DAY FROM DUAL WHERE 7 IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10010 AND `product_id`=7);
INSERT INTO `favorite` (`user_id`,`product_id`,`created_at`) SELECT 10010,(SELECT id FROM `product` WHERE `title`='露营折叠椅' LIMIT 1), NOW() - INTERVAL 6 DAY FROM DUAL WHERE (SELECT id FROM `product` WHERE `title`='露营折叠椅' LIMIT 1) IS NOT NULL AND NOT EXISTS (SELECT 1 FROM `favorite` WHERE `user_id`=10010 AND `product_id`=(SELECT id FROM `product` WHERE `title`='露营折叠椅' LIMIT 1));
