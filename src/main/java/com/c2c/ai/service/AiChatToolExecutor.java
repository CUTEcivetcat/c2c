package com.c2c.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.c2c.announcement.entity.Announcement;
import com.c2c.announcement.mapper.AnnouncementMapper;
import com.c2c.common.enums.OrderStatus;
import com.c2c.order.entity.Order;
import com.c2c.order.mapper.OrderMapper;
import com.c2c.product.entity.Product;
import com.c2c.product.entity.ProductImage;
import com.c2c.product.mapper.ProductImageMapper;
import com.c2c.product.mapper.ProductMapper;
import com.c2c.user.entity.User;
import com.c2c.user.mapper.UserMapper;
import com.c2c.wallet.entity.WalletLog;
import com.c2c.wallet.mapper.WalletLogMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * AI 客服工具执行器：大模型 Function Calling 的本地工具集。
 *
 * <p>安全约定（论文"权限收敛"素材）：所有工具只允许操作【当前登录用户】维度的数据，
 * userId 由调用方（AiChatService）从会话上下文传入，模型只传业务参数。</p>
 *
 * <p>v1 为只读工具 + 转人工引导；写操作（代留言/生成举报草稿）二期开放。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiChatToolExecutor {

    private final OrderMapper orderMapper;
    private final ProductMapper productMapper;
    private final ProductImageMapper productImageMapper;
    private final AnnouncementMapper announcementMapper;
    private final UserMapper userMapper;
    private final WalletLogMapper walletLogMapper;

    /** 订单号：14位时间戳+8位随机 */
    private static final Pattern ORDER_NO_PATTERN = Pattern.compile("(\\d{22})");

    public static final String TOOL_ORDER = "query_order_status";
    public static final String TOOL_PRODUCT = "query_product";
    public static final String TOOL_PRODUCT_SEARCH = "search_products";
    public static final String TOOL_PRODUCT_COUNT = "count_onsale_products";
    public static final String TOOL_ANNOUNCEMENT = "list_announcements";
    public static final String TOOL_WALLET = "query_wallet";
    public static final String TOOL_HANDOFF = "handoff_to_human";

    /** OpenAI tools 协议描述（注入请求体，兼容旧协议口径） */
    public String toolsJson() {
        StringBuilder sb = new StringBuilder("[");
        List<ToolSpec> specs = specs();
        for (int i = 0; i < specs.size(); i++) {
            ToolSpec s = specs.get(i);
            sb.append(tool(s.name(), s.desc(), s.schema()));
            if (i < specs.size() - 1) {
                sb.append(",");
            }
        }
        return sb.append("]").toString();
    }

    /**
     * 适配为 Spring AI {@link ToolCallback} 列表，供 {@code OpenAiChatOptions.toolCallbacks} 注册；
     * 工具执行仍委托 {@link #execute}，userId 由会话上下文闭包传入做权限收敛。
     */
    public List<ToolCallback> callbacks(Long currentUserId) {
        List<ToolCallback> callbacks = new ArrayList<>();
        for (ToolSpec s : specs()) {
            callbacks.add(new ToolCallback() {
                @Override
                public ToolDefinition getToolDefinition() {
                    return ToolDefinition.builder()
                            .name(s.name())
                            .description(s.desc())
                            .inputSchema(s.schema())
                            .build();
                }

                @Override
                public String call(String arguments) {
                    return execute(s.name(), arguments, currentUserId);
                }
            });
        }
        return callbacks;
    }

    /** 工具元数据（名称 / 描述 / JSON Schema），toolsJson 与 ToolCallback 共用 */
    private List<ToolSpec> specs() {
        return List.of(
                new ToolSpec(TOOL_ORDER, "查询当前登录用户的订单状态。orderNo 可选：提供则查指定订单，缺省查最近一笔。",
                        "{\"type\":\"object\",\"properties\":{\"orderNo\":{\"type\":\"string\",\"description\":\"22位订单号，可空\"}}}"),
                new ToolSpec(TOOL_PRODUCT, "查询商品详情与在售状态。参数 productId 为商品ID。",
                        "{\"type\":\"object\",\"properties\":{\"productId\":{\"type\":\"integer\"}},\"required\":[\"productId\"]}"),
                new ToolSpec(TOOL_PRODUCT_SEARCH, "按关键词搜索在售商品（最多5条）。用户描述想买/想找某类商品时，提取核心关键词（如 自行车、手机）调用。",
                        "{\"type\":\"object\",\"properties\":{\"keyword\":{\"type\":\"string\",\"description\":\"核心商品关键词\"}},\"required\":[\"keyword\"]}"),
                new ToolSpec(TOOL_PRODUCT_COUNT, "统计在售商品数量。问平台在售商品有多少直接调用；问“我的在售商品”时传 mine=true 只统计当前登录用户的商品。",
                        "{\"type\":\"object\",\"properties\":{\"mine\":{\"type\":\"boolean\",\"description\":\"是否只统计当前登录用户自己的在售商品，默认 false\"}}}"),
                new ToolSpec(TOOL_ANNOUNCEMENT, "列出平台最新公告（最多5条）。无参数。", "{\"type\":\"object\",\"properties\":{}}"),
                new ToolSpec(TOOL_WALLET, "查询当前登录用户的余额与最近流水（最多5条）。无参数。", "{\"type\":\"object\",\"properties\":{}}"),
                new ToolSpec(TOOL_HANDOFF, "用户要求人工/投诉/纠纷时调用，返回人工处理指引。无参数。", "{\"type\":\"object\",\"properties\":{}}")
        );
    }

    private String tool(String name, String desc, String params) {
        return "{\"type\":\"function\",\"function\":{\"name\":\"" + name + "\","
                + "\"description\":\"" + desc + "\",\"parameters\":" + params + "}}";
    }

    /** 工具元数据记录 */
    private record ToolSpec(String name, String desc, String schema) {
    }

    /** 执行工具调用，返回给模型/规则层的文本结果 */
    public String execute(String name, String argumentsJson, Long currentUserId) {
        try {
            switch (name) {
                case TOOL_ORDER:
                    return queryOrder(jsonArg(argumentsJson, "orderNo"), currentUserId);
                case TOOL_PRODUCT:
                    return queryProduct(Long.valueOf(jsonArg(argumentsJson, "productId")), currentUserId);
                case TOOL_PRODUCT_SEARCH:
                    String keyword = jsonArg(argumentsJson, "keyword");
                    if (keyword == null || keyword.trim().isEmpty()) {
                        return "请提供要搜索的商品关键词（例如：自行车、手机）。";
                    }
                    return searchProducts(keyword.trim());
                case TOOL_PRODUCT_COUNT:
                    return countOnSaleReply(Boolean.TRUE.equals(jsonBool(argumentsJson, "mine")) && currentUserId != null, currentUserId);
                case TOOL_ANNOUNCEMENT:
                    return listAnnouncements();
                case TOOL_WALLET:
                    return queryWallet(currentUserId);
                case TOOL_HANDOFF:
                    return handoff();
                default:
                    return "工具不存在：" + name;
            }
        } catch (Exception e) {
            log.warn("AI 工具执行失败: name={}, err={}", name, e.getMessage());
            return "查询失败：" + e.getMessage();
        }
    }

    /** 规则引擎兜底用：不依赖模型参数，从原始输入直接提取意图 */
    public String directQueryFromText(String userText, Long currentUserId) {
        String text = userText == null ? "" : userText;
        if (text.contains("余额") || text.contains("流水") || text.contains("钱包")) {
            return queryWallet(currentUserId);
        }
        if (text.contains("订单")) {
            Matcher m = ORDER_NO_PATTERN.matcher(text.replaceAll("\\s", ""));
            return queryOrder(m.find() ? m.group(1) : null, currentUserId);
        }
        if (text.contains("公告")) {
            return listAnnouncements();
        }
        String countReply = directCountReply(text, currentUserId);
        if (countReply != null) {
            return countReply;
        }
        if (text.contains("商品") || isShoppingSearchIntent(text)) {
            return productFromText(text);
        }
        return null;
    }

    /**
     * 本地规则的“找商品”意图：如“我想要自行车”“想买个手机”“有没有台灯”。
     * 排除订单/退款/规则等平台流程类问题，避免误判为商品搜索。
     */
    private boolean isShoppingSearchIntent(String userText) {
        String text = userText == null ? "" : userText.replaceAll("\\s", "");
        if (!text.matches(".*(想买|想找|想要|我要|求购|有没有|推荐|买个|买一个|买台|买辆|买部|找|搜).*")) {
            return false;
        }
        return !text.matches(".*(订单|退款|退货|取消|支付|付款|发货|收货|投诉|举报|人工|客服|联系|帮助|建议|反馈|评价|余额|钱包|公告|申诉|账号|密码|登录|注册|规则|流程|怎么|如何|为什么|多久|违规|下架|物流|快递|售后|发票|地址).*");
    }

    /**
     * 是否为“在售商品数量”提问（全局或“我的”）。
     */
    private boolean isOnSaleCountQuestion(String userText) {
        String text = userText == null ? "" : userText.replaceAll("\\s", "");
        if (!text.contains("在售")) {
            return false;
        }
        return text.matches(".*(多少|几件|几个|数量|总数|一共|共有|统计|共).*");
    }

    /** 是否为“我的在售商品”统计（需按当前登录用户过滤） */
    private boolean isPersonalOnSaleCountQuestion(String userText) {
        String text = userText == null ? "" : userText.replaceAll("\\s", "");
        return text.matches(".*(我的|我卖|我发布|我店铺|我自己|我有).*");
    }

    /** 在售商品数量确定性直答（0.1s 内返回，避免小模型编造数字） */
    public String directCountReply(String userText, Long currentUserId) {
        if (!isOnSaleCountQuestion(userText)) {
            return null;
        }
        boolean mine = isPersonalOnSaleCountQuestion(userText) && currentUserId != null;
        return countOnSaleReply(mine, currentUserId);
    }

    /** 自然语言找商品确定性直答（如“我想要个自行车”“想买个手机”“搜一下 iPhone”） */
    public String directProductSearchReply(String userText) {
        String text = userText == null ? "" : userText.replaceAll("\\s", "");
        if (!isShoppingSearchIntent(text)) {
            return null;
        }
        return productFromText(text);
    }

    private String countOnSaleReply(boolean mine, Long currentUserId) {
        LambdaQueryWrapper<Product> qw = new LambdaQueryWrapper<Product>()
                .eq(Product::getStatus, com.c2c.common.enums.ProductStatus.ON_SALE.getCode());
        if (mine) {
            qw.eq(Product::getSellerId, currentUserId);
        }
        Long count = productMapper.selectCount(qw);
        return mine
                ? "您当前在售商品共 " + (count == null ? 0 : count) + " 件。"
                : "平台当前在售商品共 " + (count == null ? 0 : count) + " 件。";
    }

    /** 商品ID：跟随在"商品"/"ID"/"#"之后的数字，或 /product/{id} 链接形式 */
    private static final Pattern PRODUCT_ID_PATTERN =
            Pattern.compile("(?:商品|ID|id|#|＃)\\s*(\\d{1,10})|/product/(\\d{1,10})");

    /** 规则引擎：商品查询。带ID查详情，否则用剩余文字作关键词模糊搜在售商品标题 */
    private String productFromText(String text) {
        Matcher m = PRODUCT_ID_PATTERN.matcher(text);
        if (m.find()) {
            String id = m.group(1) != null ? m.group(1) : m.group(2);
            return queryProduct(Long.valueOf(id), null);
        }
        String keyword = text.replaceAll(
                        "(搜一下|搜索|帮我|我想要|我想买|我想找|我想|我要|想买|想找|想要|求购|有没有|推荐|买一个|买个|买台|买辆|买部|买|便宜点的?|一下|帮|我|查|找|搜|有|没有|吗|呢|的|商品|东西|物品|请|给|什么|一个|一台|一辆|一部|一款|一件|个|台|辆|部|款|件)", "")
                .replaceAll("[\\s,，。？?！!]+", "").trim();
        if (keyword.isEmpty()) {
            return "请告诉我商品名称（例如\"搜一下 自行车\"）或商品ID（例如\"商品12\"）。";
        }
        return searchProducts(keyword);
    }

    /**
     * 按关键词搜索在售商品，最多5条。
     * 先走全文索引（ngram，按 2 字切词），无命中再退回 LIKE（单字关键词短于 ngram_token_size 时全文索引查不到）。
     */
    private String searchProducts(String keyword) {
        List<Product> list = productMapper.selectList(new LambdaQueryWrapper<Product>()
                .eq(Product::getStatus, 1)
                .apply("MATCH(title, description) AGAINST({0} IN BOOLEAN MODE)", "\"" + keyword.replace("\\", "").replace("\"", "") + "\"")
                .orderByDesc(Product::getCreatedAt)
                .last("LIMIT 5"));
        if (list.isEmpty()) {
            list = productMapper.selectList(new LambdaQueryWrapper<Product>()
                    .eq(Product::getStatus, 1)
                    .like(Product::getTitle, keyword)
                    .orderByDesc(Product::getCreatedAt)
                    .last("LIMIT 5"));
        }
        if (list.isEmpty()) {
            return "没有找到与\"" + keyword + "\"相关的在售商品，换个关键词试试～";
        }
        StringBuilder sb = new StringBuilder("找到 " + list.size() + " 个在售商品：");
        for (Product p : list) {
            sb.append("\n· 《").append(p.getTitle()).append("》 ¥").append(p.getPrice())
              .append("，商品ID ").append(p.getId()).append("，链接：/product/").append(p.getId());
        }
        sb.append("\n想看详情可以发\"商品+ID\"，例如：商品").append(list.get(0).getId());
        return sb.toString();
    }

    private String queryOrder(String orderNo, Long userId) {
        Order order;
        if (orderNo != null && !orderNo.isEmpty()) {
            order = orderMapper.selectOne(new LambdaQueryWrapper<Order>().eq(Order::getOrderNo, orderNo));
            if (order == null) {
                return "未找到订单号 " + orderNo + "，请核对后重试。";
            }
            if (!order.getBuyerId().equals(userId) && !order.getSellerId().equals(userId)) {
                return "该订单不属于当前账号，无权查看。";
            }
        } else {
            List<Order> orders = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                    .and(w -> w.eq(Order::getBuyerId, userId).or().eq(Order::getSellerId, userId))
                    .orderByDesc(Order::getCreatedAt)
                    .last("LIMIT 1"));
            if (orders.isEmpty()) {
                return "当前账号还没有订单。";
            }
            order = orders.get(0);
        }
        String status = OrderStatus.getTextByCode(order.getStatus());
        String role = order.getBuyerId().equals(userId) ? "买家" : "卖家";
        return "订单 " + order.getOrderNo() + "（" + order.getProductTitle() + "），金额 ¥"
                + order.getTotalAmount() + "，状态：" + status + "（你是" + role + "）。"
                + hintByStatus(order.getStatus());
    }

    private String hintByStatus(int status) {
        switch (status) {
            case 0: return "请在30分钟内完成支付，超时将自动取消。";
            case 1: return "已支付待发货，可提醒卖家尽快发货。";
            case 2: return "已发货，收到商品后请在订单页确认收货。";
            case 4: return "交易已完成，可进入订单页评价。";
            case 5: return "订单已取消。";
            default: return "";
        }
    }

    private String queryProduct(Long productId, Long userId) {
        Product p = productMapper.selectById(productId);
        if (p == null) {
            return "商品不存在（ID: " + productId + "）。";
        }
        String status = com.c2c.common.enums.ProductStatus.getTextByCode(p.getStatus());
        String cover = "";
        ProductImage img = productImageMapper.selectOne(new LambdaQueryWrapper<ProductImage>()
                .eq(ProductImage::getProductId, p.getId()).orderByAsc(ProductImage::getSortOrder).last("LIMIT 1"));
        if (img != null) {
            cover = "，图片：" + img.getUrl();
        }
        return "《"+ p.getTitle() + "》售价 ¥" + p.getPrice() + "，状态：" + status + cover
                + "。商品链接：/product/" + p.getId();
    }

    private String listAnnouncements() {
        List<Announcement> list = announcementMapper.selectList(new LambdaQueryWrapper<Announcement>()
                .eq(Announcement::getStatus, 1)
                .orderByDesc(Announcement::getPinned)
                .orderByDesc(Announcement::getCreatedAt)
                .last("LIMIT 5"));
        if (list.isEmpty()) {
            return "暂无已发布的平台公告。";
        }
        StringBuilder sb = new StringBuilder("最新平台公告：");
        for (Announcement a : list) {
            sb.append("\n· ").append(a.getTitle());
        }
        return sb.toString();
    }

    private String queryWallet(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return "用户不存在。";
        }
        List<WalletLog> logs = walletLogMapper.selectList(new LambdaQueryWrapper<WalletLog>()
                .eq(WalletLog::getUserId, userId)
                .orderByDesc(WalletLog::getCreatedAt)
                .last("LIMIT 5"));
        StringBuilder sb = new StringBuilder("当前余额 ¥" + user.getBalance() + "。最近流水：");
        if (logs.isEmpty()) {
            sb.append("暂无。");
        } else {
            for (WalletLog l : logs) {
                sb.append("\n· ").append(l.getType()).append(" ")
                        .append(l.getAmount().compareTo(java.math.BigDecimal.ZERO) >= 0 ? "+" : "")
                        .append(l.getAmount()).append("（").append(l.getRemark() == null ? "" : l.getRemark()).append("）");
            }
        }
        return sb.toString();
    }

    private String handoff() {
        return "如需人工处理（投诉/纠纷/违规申诉），请：商品页点「举报该商品」、订单页点「联系对方」，"
                + "或在「个人中心 → 我的整改申诉」提交；管理员会在审核工作台处理。";
    }

    /** 从模型返回的 arguments JSON 里取布尔参数（容错解析，缺省 false） */
    private Boolean jsonBool(String json, String key) {
        if (json == null) {
            return false;
        }
        try {
            Object v = cn.hutool.json.JSONUtil.parseObj(json).get(key);
            if (v instanceof Boolean) {
                return (Boolean) v;
            }
            return v != null && Boolean.parseBoolean(String.valueOf(v));
        } catch (Exception e) {
            return false;
        }
    }

    /** 从模型返回的 arguments JSON 里取字符串参数（容错解析） */
    private String jsonArg(String json, String key) {
        if (json == null) {
            return null;
        }
        try {
            cn.hutool.json.JSONObject obj = cn.hutool.json.JSONUtil.parseObj(json);
            return obj.getStr(key);
        } catch (Exception e) {
            return null;
        }
    }
}
