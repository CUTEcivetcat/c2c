package com.c2c.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.c2c.common.enums.ProductStatus;
import com.c2c.common.exception.BusinessException;
import com.c2c.common.lock.RedisLock;
import com.c2c.common.utils.PageUtil;
import com.c2c.system.constant.SysConfigKey;
import com.c2c.order.entity.Order;
import com.c2c.order.delegate.ProductDelegate;
import com.c2c.order.delegate.UserDelegate;
import com.c2c.order.mapper.OrderMapper;
import com.c2c.order.mq.OrderEventPublisher;
import com.c2c.order.service.LogisticsSimulator;
import com.c2c.order.service.OrderNoticeService;
import com.c2c.order.service.OrderService;
import com.c2c.product.dto.ProductVO;
import com.c2c.wallet.service.WalletService;
import com.c2c.coupon.service.CouponService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 订单服务实现类
 * <p>实现订单全流程的状态流转：通过 Feign 调用商品、用户服务校验数据，
 * 通过 MQ 发布订单事件，并对同一商品/订单加锁防止并发重复操作。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private static final java.security.SecureRandom ORDER_NO_RANDOM = new java.security.SecureRandom();

    private final OrderMapper orderMapper;
    private final ProductDelegate productDelegate;
    private final UserDelegate userDelegate;
    private final OrderEventPublisher eventPublisher;
    private final WalletService walletService;
    private final CouponService couponService;
    private final ObjectMapper objectMapper;
    private final OrderNoticeService orderNoticeService;
    private final RedisLock redisLock;
    private final LogisticsSimulator logisticsSimulator;
    private final com.c2c.system.service.SysConfigService sysConfigService;

    @Override
    @Transactional
    public Map<String, Object> create(Long productId, Long addressId, Long userCouponId, Long buyerId) {
        String lockKey = "order:lock:product:" + productId;
        String lockValue = UUID.randomUUID().toString();
        if (!redisLock.tryLock(lockKey, lockValue, Duration.ofSeconds(15))) {
            throw new BusinessException("操作太频繁，请稍后再试");
        }
        try {
        Map<String, Object> productResp = productDelegate.getProduct(productId, buyerId);
            @SuppressWarnings("unchecked")
            Map<String, Object> product = (Map<String, Object>) productResp.get("data");
            if (product == null) {
                throw new BusinessException("商品不存在");
            }

            Long sellerId = Long.valueOf(product.get("sellerId").toString());
            if (sellerId.equals(buyerId)) {
                throw new BusinessException("不能购买自己的商品");
            }

            Integer productStatus = Integer.valueOf(product.get("status").toString());
            if (productStatus != ProductStatus.ON_SALE.getCode()) {
                throw new BusinessException("商品当前不可购买");
            }

            Map<String, Object> addrResp = userDelegate.getAddress(addressId, buyerId);
            @SuppressWarnings("unchecked")
            Map<String, Object> address = (Map<String, Object>) addrResp.get("data");
            if (address == null) {
                throw new BusinessException("收货地址不存在");
            }

            String orderNo = generateOrderNo();
            BigDecimal price = new BigDecimal(product.get("price").toString());
            BigDecimal freight = new BigDecimal(product.getOrDefault("freightAmount", "0").toString());
            BigDecimal orderAmount = price.add(freight);

            // 选券抵扣：校验券归属/状态/门槛/分类，得到抵扣额；应付 = 商品价+运费 - 抵扣
            BigDecimal discount = BigDecimal.ZERO;
            Long couponId = null;
            if (userCouponId != null) {
                Long categoryId = product.get("categoryId") == null ? null : Long.valueOf(product.get("categoryId").toString());
                Map<String, Object> calc = couponService.calculate(userCouponId, buyerId, orderAmount, categoryId);
                discount = (BigDecimal) calc.get("discountAmount");
                couponId = userCouponId;
            }
            BigDecimal payable = orderAmount.subtract(discount);

            Order order = new Order();
            order.setOrderNo(orderNo);
            order.setBuyerId(buyerId);
            order.setSellerId(sellerId);
            order.setProductId(productId);
            order.setProductTitle(String.valueOf(product.get("title")));
            order.setProductImage(firstImageUrl(product.get("images")));
            order.setPrice(price);
            order.setFreightAmount(freight);
            order.setCouponId(couponId);
            order.setDiscountAmount(discount);
            order.setTotalAmount(payable);
            order.setAddressId(addressId);
            order.setAddressSnapshot(buildAddressSnapshot(address));
            order.setStatus(0);
            orderMapper.insert(order);

            // 选券则在待支付期间锁定券，防同一券被多单占用；占用失败整单回滚
            if (couponId != null) {
                couponService.reserve(couponId, order.getId(), buyerId);
            }

            productDelegate.updateStatus(productId, ProductStatus.RESERVED.getCode());
            eventPublisher.publishOrderCreated(order.getId(), orderNo);
            eventPublisher.publishOrderTimeout(order.getId());

            log.info("order created: orderId={}, orderNo={}, buyerId={}, sellerId={}",
                    order.getId(), orderNo, buyerId, sellerId);

            Map<String, Object> result = new HashMap<>();
            result.put("orderId", order.getId());
            result.put("orderNo", orderNo);
            result.put("totalAmount", order.getTotalAmount());
            result.put("discountAmount", order.getDiscountAmount());
            result.put("status", 0);
            result.put("expireTime", LocalDateTime.now().plusMinutes(30).toString());
            return result;
        } finally {
            redisLock.unlock(lockKey, lockValue);
        }
    }

    @Override
    public Order getDetail(Long orderId, Long userId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        if (!order.getBuyerId().equals(userId) && !order.getSellerId().equals(userId)) {
            throw new BusinessException("无权查看该订单");
        }
        // 已支付未发货且开启自动发货：告知前端系统代发的截止时间
        int autoShipMinutes = sysConfigService.getInt(SysConfigKey.ORDER_AUTO_SHIP_MINUTES, 0);
        if (order.getStatus() == 1 && autoShipMinutes > 0 && order.getPaymentTime() != null) {
            order.setAutoShipAt(order.getPaymentTime().plusMinutes(autoShipMinutes));
        }
        return order;
    }

    @Override
    public Page<Order> getBuyerList(Long buyerId, Integer status, int page, int size) {
        page = PageUtil.normalizePage(page);
        size = PageUtil.normalizeSize(size);
        LambdaQueryWrapper<Order> w = new LambdaQueryWrapper<Order>()
                .eq(Order::getBuyerId, buyerId)
                .orderByDesc(Order::getCreatedAt);
        if (status != null) {
            w.eq(Order::getStatus, status);
        }
        Page<Order> result = orderMapper.selectPage(new Page<>(page, size), w);
        log.info("买家订单列表: buyerId={}, status={}, page={}, size={}, total={}", buyerId, status, page, size, result.getTotal());
        return result;
    }

    @Override
    public Page<Order> getSellerList(Long sellerId, Integer status, int page, int size) {
        page = PageUtil.normalizePage(page);
        size = PageUtil.normalizeSize(size);
        LambdaQueryWrapper<Order> w = new LambdaQueryWrapper<Order>()
                .eq(Order::getSellerId, sellerId)
                .orderByDesc(Order::getCreatedAt);
        if (status != null) {
            w.eq(Order::getStatus, status);
        }
        Page<Order> result = orderMapper.selectPage(new Page<>(page, size), w);
        log.info("卖家订单列表: sellerId={}, status={}, page={}, size={}, total={}", sellerId, status, page, size, result.getTotal());
        return result;
    }

    @Override
    @Transactional
    public void pay(Long orderId, Long buyerId) {
        String lockKey = "order:lock:pay:" + orderId;
        String lockValue = UUID.randomUUID().toString();
        if (!redisLock.tryLock(lockKey, lockValue, Duration.ofSeconds(10))) {
            throw new BusinessException("操作太频繁，请稍后再试");
        }
        try {
        Order order = orderMapper.selectById(orderId);
            if (order == null || !order.getBuyerId().equals(buyerId)) {
                throw new BusinessException("订单不存在");
            }
            if (order.getStatus() != 0) {
                throw new BusinessException("当前订单状态不允许支付");
            }

            // 有券先锁定（原子置已使用，防同一券被多单占用）；失败则整单回滚，不扣款
            if (order.getCouponId() != null) {
                couponService.markUsed(order.getCouponId(), orderId, buyerId);
            }

            // 余额扣款，资金进入平台托管（escrow）；确认收货后打款卖家，取消则全额退款
            BigDecimal amount = order.getTotalAmount();
            walletService.deductBalance(buyerId, amount, orderId, "订单支付 #" + order.getOrderNo());

            order.setStatus(1);
            order.setPaymentMethod("balance");
            order.setPaymentTime(LocalDateTime.now());
            order.setEscrow(amount);
            orderMapper.updateById(order);

            // 【G4 接入点②】支付成功通知）：
            orderNoticeService.notifyOrderEvent(order, "订单已支付，等待卖家发货");
            // 卖家侧：明确提醒尽快发货（开启自动发货时附带系统代发时限）
            int autoShipMinutes = sysConfigService.getInt(SysConfigKey.ORDER_AUTO_SHIP_MINUTES, 0);
            orderNoticeService.notifySeller(order, autoShipMinutes > 0
                    ? "您有新订单待发货，请在 " + autoShipMinutes + " 分钟内发货，超时系统将自动代为发货"
                    : "您有新订单待发货，请尽快发货");

            eventPublisher.publishOrderPaid(orderId);
            log.info("order paid into escrow: orderId={}, amount={}", orderId, amount);
        } finally {
            redisLock.unlock(lockKey, lockValue);
        }
    }

    @Override
    public void ship(Long orderId, Long sellerId, String shipCompany, String shipNo) {
        Order order = orderMapper.selectById(orderId);
        if (order == null || !order.getSellerId().equals(sellerId)) {
            throw new BusinessException("订单不存在");
        }
        if (order.getStatus() != 1) {
            throw new BusinessException("当前订单状态不允许发货");
        }
        // 卖家未填运单：由模拟物流公司自动生成；只填了公司没填单号时补单号（反之亦然）
        Map<String, String> waybill = logisticsSimulator.createWaybill();
        if (isBlank(shipCompany)) shipCompany = waybill.get("shipCompany");
        if (isBlank(shipNo)) shipNo = waybill.get("shipNo");

        order.setStatus(2);
        order.setShipType(0);
        order.setShipCompany(shipCompany);
        order.setShipNo(shipNo);
        order.setShipTime(LocalDateTime.now());
        orderMapper.updateById(order);
        // 【G4 接入点③】发货通知（shipNo 可空，拼接前注意判空）：
        orderNoticeService.notifyOrderEvent(order, "卖家已发货（" + shipCompany + " " + shipNo + "），请注意查收");
        log.info("order shipped: orderId={}, shipType=manual", orderId);
    }

    @Override
    public List<Map<String, Object>> trace(Long orderId, Long userId) {
        Order order = getDetail(orderId, userId);
        if (order.getStatus() < 2) {
            throw new BusinessException("订单尚未发货，暂无物流轨迹");
        }
        return logisticsSimulator.trace(order.getShipTime(), order.getReceiveTime(), order.getShipCompany(), order.getShipNo());
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    @Override
    @Transactional
    public void receive(Long orderId, Long buyerId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null || !order.getBuyerId().equals(buyerId)) {
            throw new BusinessException("订单不存在");
        }
        if (order.getStatus() != 2) {
            throw new BusinessException("当前订单状态不允许收货");
        }

        // 平台托管金额打给卖家
        if (order.getEscrow() != null && order.getEscrow().compareTo(BigDecimal.ZERO) > 0) {
            walletService.receive(order.getSellerId(), order.getEscrow(), orderId,
                    "订单收款 #" + order.getOrderNo());
        }

        order.setStatus(4);
        order.setReceiveTime(LocalDateTime.now());
        order.setCompleteTime(LocalDateTime.now());
        order.setEscrow(null);
        orderMapper.updateById(order);

        // 交易完成，商品标记已售
        productDelegate.updateStatus(order.getProductId(), ProductStatus.SOLD.getCode());
        // 【G4 接入点④】确认收货/交易完成通知：
        orderNoticeService.notifyOrderEvent(order, "订单已完成，感谢交易 🎉");
        log.info("order received and completed: orderId={}", orderId);
    }

    @Override
    @Transactional
    public void cancel(Long orderId, Long userId, String reason) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) {
            throw new BusinessException("订单不存在");
        }
        if (!order.getBuyerId().equals(userId) && !order.getSellerId().equals(userId)) {
            throw new BusinessException("无权操作该订单");
        }
        Integer statusBefore = order.getStatus();
        if (statusBefore != 0 && statusBefore != 1) {
            throw new BusinessException("当前订单状态不允许取消");
        }
        boolean needRefund = statusBefore == 1
                && order.getEscrow() != null && order.getEscrow().compareTo(BigDecimal.ZERO) > 0;

        // 条件更新抢占状态：与支付/发货并发时只有一个能成功，防止互相覆盖（字符串列名，避免 Lambda 缓存依赖）
        int updated = orderMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<Order>()
                .eq("id", orderId)
                .in("status", 0, 1)
                .set("status", 5)
                .set("cancel_time", LocalDateTime.now())
                .set("cancel_reason", reason)
                .set("escrow", null));
        if (updated == 0) {
            throw new BusinessException("订单状态已变化，请刷新后重试");
        }

        // 已支付（有托管金）取消 → 全额退款给买家
        if (needRefund) {
            walletService.refund(order.getBuyerId(), order.getEscrow(), orderId,
                    "订单退款 #" + order.getOrderNo());
        }
        // 取消订单释放已使用券（未支付券本就未锁定，方法内按状态兜底）
        if (order.getCouponId() != null) {
            couponService.releaseAfterCancel(order.getCouponId(), orderId);
        }
        // 未支付/已支付未发货的订单取消后，商品恢复在售
        productDelegate.updateStatus(order.getProductId(), ProductStatus.ON_SALE.getCode());
        // 【G4 接入点⑥】取消订单通知：
        orderNoticeService.notifyOrderEvent(order, "订单已取消：" + (reason == null ? "无" : reason));
        log.info("order cancelled: orderId={}, statusBefore={}", orderId, statusBefore);
    }

    /** 订单号：时间戳(14位) + 8位安全随机后缀；生成后查重（order_no 有唯一索引兜底），冲突重试 3 次 */
    private String generateOrderNo() {
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        for (int i = 0; i < 3; i++) {
            String suffix = String.format("%08d", ORDER_NO_RANDOM.nextInt(100_000_000));
            String orderNo = date + suffix;
            Long exists = orderMapper.selectCount(new LambdaQueryWrapper<Order>().eq(Order::getOrderNo, orderNo));
            if (exists == 0) {
                return orderNo;
            }
            log.warn("订单号冲突，重试生成: orderNo={}", orderNo);
        }
        // 极低概率：退回纳秒后缀保证可用（唯一索引仍兜底）
        return date + System.nanoTime() % 1_000_000_000L;
    }

    private String firstImageUrl(Object images) {
        if (!(images instanceof List) || ((List<?>) images).isEmpty()) {
            return "";
        }
        Object first = ((List<?>) images).get(0);
        if (first instanceof Map) {
            Object url = ((Map<?, ?>) first).get("url");
            return url == null ? "" : url.toString();
        }
        if (first instanceof ProductVO.ImageVO) {
            return ((ProductVO.ImageVO) first).getUrl();
        }
        return "";
    }

    /** 地址快照：对象序列化生成（自动转义引号等特殊字符，避免手工拼 JSON 破坏格式） */
    private String buildAddressSnapshot(Map<String, Object> address) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("receiverName", address.getOrDefault("receiverName", ""));
        snapshot.put("phone", address.getOrDefault("phone", ""));
        snapshot.put("province", address.getOrDefault("province", ""));
        snapshot.put("city", address.getOrDefault("city", ""));
        snapshot.put("district", address.getOrDefault("district", ""));
        snapshot.put("detail", address.getOrDefault("detail", ""));
        try {
            return objectMapper.writeValueAsString(snapshot);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new BusinessException("地址快照生成失败");
        }
    }
}
