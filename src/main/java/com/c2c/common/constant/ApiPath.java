package com.c2c.common.constant;

/**
 * 接口 URL 常量（统一管理）。
 *
 * <p>所有 Controller 的 {@code @RequestMapping} 与各方法映射统一引用本接口的常量，
 * 避免魔法字符串散落在各控制器里。修改路径时只需改这里一处。
 *
 * <p>注意：本常量<b>不含</b> context-path（{@code /api/v1}），
 * 与 {@code AuthTokenFilter} 白名单使用的路径一致。
 */
public interface ApiPath {

    // ==================== 用户模块 /user ====================
    String USER = "/user";
    String USER_SMS_SEND = "/user/sms/send";
    String USER_LOGIN = "/user/login";
    String USER_WECHAT_LOGIN = "/user/wechat-login";
    String USER_REGISTER = "/user/register";
    String USER_RESET_PASSWORD = "/user/reset-password";
    String USER_CHANGE_PASSWORD = "/user/change-password";
    String USER_BIND_PHONE = "/user/bind-phone";
    String USER_BIND_EMAIL = "/user/bind-email";
    String USER_LOGOUT = "/user/logout";
    String USER_REFRESH = "/user/refresh";
    String USER_PROFILE = "/user/profile";
    String USER_PROFILE_ID = "/user/profile/{userId}";
    String USER_ADMIN_LIST = "/user/admin/list";
    String USER_ADMIN_COUNT = "/user/admin/count";

    // ==================== 收货地址 /user/address ====================
    String ADDRESS = "/user/address";
    String ADDRESS_ID = "/user/address/{id}";
    String ADDRESS_DEFAULT = "/user/address/{id}/default";

    // ==================== 商品 /product ====================
    String PRODUCT = "/product";
    String PRODUCT_ID = "/product/{id}";
    String PRODUCT_LIST = "/product/list";
    String PRODUCT_STATUS = "/product/{id}/status";
    String PRODUCT_MY_PUBLISHED = "/product/my/published";
    String PRODUCT_USER_ID = "/product/user/{userId}";
    String PRODUCT_IDS = "/product/ids";
    String PRODUCT_ADMIN_LIST = "/product/admin/list";
    String PRODUCT_ADMIN_COUNT = "/product/admin/count";
    String PRODUCT_ADMIN_BAN = "/product/admin/{id}/ban";
    String PRODUCT_ADMIN_RESTORE = "/product/admin/{id}/restore";

    // ==================== 分类 /product/category ====================
    String CATEGORY = "/product/category";
    String CATEGORY_ADMIN = "/product/admin/category";
    String CATEGORY_ADMIN_ID = "/product/admin/category/{id}";

    // ==================== 购买意向 /product/intent ====================
    String INTENT = "/product/intent";
    String INTENT_CREATE = "/product/intent/{productId}";
    String INTENT_MY = "/product/intent/my";
    String INTENT_SELLER = "/product/intent/seller";
    String INTENT_REPLY = "/product/intent/{id}/reply";
    String INTENT_CLOSE = "/product/intent/{id}/close";
    String INTENT_DEAL = "/product/intent/{id}/deal";

    // ==================== 商品评论 /product/comment ====================
    String COMMENT = "/product/comment";
    String COMMENT_ID = "/product/comment/{id}";

    // ==================== 文件上传 /upload ====================
    String UPLOAD = "/upload";
    String UPLOAD_IMAGE = "/upload/image";
    String UPLOAD_IMAGES = "/upload/images";

    /** 商品占位图（公开 GET）：按文字生成 SVG，无图商品的默认封面 */
    String PLACEHOLDER = "/placeholder.svg";

    // ==================== 订单 /order ====================
    String ORDER = "/order";
    String ORDER_ID = "/order/{id}";
    String ORDER_LIST = "/order/list";
    String ORDER_SELL_LIST = "/order/sell/list";
    String ORDER_PAY = "/order/{id}/pay";
    String ORDER_SHIP = "/order/{id}/ship";
    /** 模拟物流轨迹（买家或卖家可查） */
    String ORDER_TRACE = "/order/{id}/trace";
    /** 随机生成一组模拟运单（快递公司 + 运单号），供卖家手动发货时一键填充 */
    String ORDER_WAYBILL = "/order/waybill";
    String ORDER_RECEIVE = "/order/{id}/receive";
    String ORDER_CANCEL = "/order/{id}/cancel";
    String ORDER_ADMIN_LIST = "/order/admin/list";
    String ORDER_ADMIN_COUNT_TODAY = "/order/admin/count-today";

    // ==================== 即时通讯 /im ====================
    String IM = "/im";
    String IM_CONVERSATION_LIST = "/im/conversation/list";
    String IM_CONVERSATION = "/im/conversation";
    String IM_MESSAGE_ID = "/im/message/{conversationId}";
    String IM_MESSAGE = "/im/message";
    String IM_MESSAGE_READ = "/im/message/{conversationId}/read";
    String IM_UNREAD_COUNT = "/im/unread/count";
    String IM_UNREAD_LATEST = "/im/unread/latest";

    // ==================== 收藏 /favorite ====================
    String FAVORITE = "/favorite";
    String FAVORITE_ID = "/favorite/{productId}";
    String FAVORITE_LIST = "/favorite/list";
    String FAVORITE_CHECK = "/favorite/check/{productId}";

    // ==================== 评分 /rating ====================
    String RATING = "/rating";
    String RATING_USER_ID = "/rating/user/{userId}";
    String RATING_ORDER_ID = "/rating/order/{orderId}";

    // ==================== 举报 /report（登录用户可提交） ====================
    String REPORT = "/report";
    String REPORT_CREATE = "/report";
    String REPORT_MY = "/report/my";

    // ==================== 整改申诉 /appeal（卖家可提交） ====================
    String APPEAL = "/appeal";
    String APPEAL_CREATE = "/appeal";
    String APPEAL_MY = "/appeal/my";

    // ==================== 审核工作台 /review（审核员 role=2 或管理员） ====================
    String REVIEW_REPORTS = "/review/reports";
    String REVIEW_REPORT_DETAIL = "/review/reports/{id}";
    String REVIEW_REPORT_HANDLE = "/review/reports/{id}/handle";
    String REVIEW_APPEALS = "/review/appeals";
    String REVIEW_APPEAL_DETAIL = "/review/appeals/{id}";
    String REVIEW_APPEAL_HANDLE = "/review/appeals/{id}/handle";
    String REVIEW_NICKNAME_LIST = "/review/nickname/list";
    String REVIEW_NICKNAME_HANDLE = "/review/nickname/{id}/handle";

    // ==================== 管理端 /admin ====================
    String ADMIN = "/admin";
    String ADMIN_LOGIN = "/admin/login";
    String ADMIN_DASHBOARD_SUMMARY = "/admin/dashboard/summary";
    String ADMIN_DASHBOARD_TRENDS = "/admin/dashboard/trends";
    String ADMIN_USERS = "/admin/users";
    String ADMIN_USER_STATUS = "/admin/users/{userId}/status";
    String ADMIN_USER_ROLES = "/admin/users/roles";
    String ADMIN_USER_ROLE = "/admin/users/{userId}/role";
    // 管理端安全：二级密码 / 次级管理员 / 删除账户
    String ADMIN_AUTH_SECONDARY_PASSWORD = "/admin/auth/secondary-password";
    String ADMIN_AUTH_SECONDARY_ADMINS = "/admin/auth/secondary-admins";
    String ADMIN_AUTH_SECONDARY_ADMIN_ID = "/admin/auth/secondary-admins/{id}";
    String ADMIN_USER_DELETE = "/admin/users/{userId}";
    String ADMIN_PRODUCTS = "/admin/products";
    String ADMIN_PRODUCT_STATUS = "/admin/products/{id}/status";
    String ADMIN_ORDERS = "/admin/orders";

    // ==================== 平台公告 /announcement ====================
    String ANNOUNCEMENT_LIST = "/announcement/list";
    String ANNOUNCEMENT_LATEST = "/announcement/latest";
    String ANNOUNCEMENT_FORCE = "/announcement/force";
    String ANNOUNCEMENT_PUBLISH = "/announcement/publish";
    String ANNOUNCEMENT_ADMIN_LIST = "/admin/announcement/list";
    String ANNOUNCEMENT_ADMIN = "/admin/announcement";
    String ANNOUNCEMENT_ADMIN_ID = "/admin/announcement/{id}";
    String ANNOUNCEMENT_ADMIN_STATUS = "/admin/announcement/{id}/status";

    // ==================== 钱包 /user/wallet ====================
    String WALLET_PROFILE = "/user/wallet/profile";
    String WALLET_RECHARGE = "/user/wallet/recharge";
    String WALLET_RECHARGE_CARD = "/user/wallet/recharge/card";
    String WALLET_WITHDRAW = "/user/wallet/withdraw";
    /** 充值二维码票据：PC 端生成短期票据，H5 凭票据充值 */
    String WALLET_RECHARGE_TICKET = "/user/wallet/recharge/ticket";
    /** H5 凭票据充值（票据鉴权，不走登录态） */
    String WALLET_RECHARGE_BY_TICKET = "/user/wallet/recharge/confirm";
    // ==================== 演示银行卡 /user/wallet/bank-cards ====================
    String BANK_CARD_LIST = "/user/wallet/bank-cards";
    String BANK_CARD = "/user/wallet/bank-cards";
    String BANK_CARD_ID = "/user/wallet/bank-cards/{id}";
    String BANK_CARD_DEFAULT = "/user/wallet/bank-cards/{id}/default";

    // ==================== 活动弹窗 /popup ====================
    String POPUP_ACTIVE = "/popup/active";
    String POPUP_ADMIN_LIST = "/admin/popup/list";
    String POPUP_ADMIN = "/admin/popup";
    String POPUP_ADMIN_ID = "/admin/popup/{id}";
    String POPUP_ADMIN_STATUS = "/admin/popup/{id}/status";

    // ==================== AI 智能发布 /ai（需登录） ====================
    String AI = "/ai";
    String AI_INTELLIGENT_PUBLISH = "/ai/intelligent-publish";
    /** AI 辅助发布结果反馈（是否采纳/修改，用于评测指标） */
    String AI_PUBLISH_FEEDBACK = "/ai/publish/feedback";
    /** AI 智能客服（登录用户；助手会话内发消息走此接口） */
    String AI_CHAT = "/ai/chat";
    String AI_CHAT_FAQ = "/ai/chat/faq-suggestions";
    String AI_CHAT_STATUS = "/ai/chat/status";
    /** 管理端 FAQ 知识库维护（需管理员 ai 权限） */
    String AI_FAQ_ADMIN_LIST = "/admin/faq/list";
    String AI_FAQ_ADMIN = "/admin/faq";
    String AI_FAQ_ADMIN_ID = "/admin/faq/{id}";
    String AI_FAQ_ADMIN_STATUS = "/admin/faq/{id}/status";
    /** 管理端 AI 客服对话看板（需管理员 ai 权限） */
    String AI_CHAT_ADMIN_LIST = "/admin/ai/chat/list";
    String AI_CHAT_ADMIN_STATS = "/admin/ai/chat/stats";
    String AI_CHAT_ADMIN_EXPORT = "/admin/ai/chat/export";
    /** 管理端 AI 配置（模型与提示词，Key 脱敏） */
    String ADMIN_AI_CONFIG = "/admin/ai/config";
    /** 管理端 AI 辅助发布日志与统计/导出（需管理员 ai 权限） */
    String AI_PUBLISH_ADMIN_LIST = "/admin/ai/publish-logs";
    String AI_PUBLISH_ADMIN_STATS = "/admin/ai/publish-logs/stats";
    String AI_PUBLISH_ADMIN_EXPORT = "/admin/ai/publish-logs/export";

    // ==================== 低碳循环 /eco（用户统计需登录；/admin/eco 需管理端 DASHBOARD 权限） ====================
    String ECO_USER_STATS = "/eco/user/stats";
    String ADMIN_ECO_OVERVIEW = "/admin/eco/overview";
    String ADMIN_ECO_TREND = "/admin/eco/trend";

    // ==================== 系统运行配置 /admin/config（仅总管理员） ====================
    String ADMIN_CONFIG = "/admin/config";

    // ==================== 优惠券 /coupon（用户端需登录） ====================
    String COUPON_AVAILABLE = "/coupon/available";
    String COUPON_MY = "/coupon/my";
    String COUPON_CLAIM = "/coupon/{couponId}/claim";
    String COUPON_CALC = "/coupon/calc";

    // ==================== 优惠券管理 /admin/coupon（需管理员 coupon 权限） ====================
    String ADMIN_COUPON_LIST = "/admin/coupon/list";
    String ADMIN_COUPON = "/admin/coupon";
    String ADMIN_COUPON_ID = "/admin/coupon/{id}";
    String ADMIN_COUPON_STATUS = "/admin/coupon/{id}/status";
    String ADMIN_COUPON_GRANT = "/admin/coupon/{id}/grant";

    // ==================== 意见建议反馈 /suggestion（用户端需登录） ====================
    String SUGGESTION = "/suggestion";
    String SUGGESTION_MY = "/suggestion/my";
    // 管理端建议反馈（需管理员 review 权限）
    String ADMIN_SUGGESTION_LIST = "/admin/suggestion/list";
    String ADMIN_SUGGESTION_REPLY = "/admin/suggestion/{id}/reply";
}
