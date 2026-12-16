package com.c2c.order.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.c2c.order.entity.Order;
import com.c2c.order.mapper.OrderMapper;
import com.c2c.order.service.LogisticsSimulator;
import com.c2c.order.service.OrderNoticeService;
import com.c2c.system.constant.SysConfigKey;
import com.c2c.system.service.SysConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 订单自动发货 + 发货提醒任务（每 60 秒扫描一次）。
 *
 * <p>配置 {@code order.auto-ship-minutes}（后台「系统设置」可改，0 = 关闭）：
 * 买家付款后超过该分钟数仍未发货 → 系统调用模拟物流生成运单并代为发货（ship_type=1）。</p>
 *
 * <p>发货提醒：付款后经过时限的一半仍未发货时，给卖家发一次提醒（Redis 键去重，只提醒一次）。</p>
 *
 * <p>并发安全：与"卖家恰好同时发货"竞争时，条件更新（status=1 才改）保证只有一方成功。</p>
 *
 * @author wzh
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderAutoShipTask {

    private final OrderMapper orderMapper;
    private final LogisticsSimulator logisticsSimulator;
    private final OrderNoticeService orderNoticeService;
    private final SysConfigService sysConfigService;
    private final StringRedisTemplate redisTemplate;

    @Scheduled(fixedDelay = 60_000, initialDelay = 90_000)
    public void autoShipAndRemind() {
        try {
            doAutoShipAndRemind();
        } catch (Exception e) {
            // Redis/数据库暂不可用时只记一行告警，不刷整屏堆栈；下一分钟会重试
            log.warn("自动发货任务本次执行失败，将在下一轮重试: {}", e.getMessage());
        }
    }

    private void doAutoShipAndRemind() {
        int minutes = sysConfigService.getInt(SysConfigKey.ORDER_AUTO_SHIP_MINUTES, 0);
        if (minutes <= 0) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        List<Order> paidOrders = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .select(Order::getId, Order::getOrderNo, Order::getBuyerId, Order::getSellerId,
                        Order::getProductId, Order::getPaymentTime)
                .eq(Order::getStatus, 1)
                .lt(Order::getPaymentTime, now.minusMinutes(minutes / 2)));
        for (Order order : paidOrders) {
            if (order.getPaymentTime() == null) {
                continue;
            }
            LocalDateTime deadline = order.getPaymentTime().plusMinutes(minutes);
            if (deadline.isAfter(now)) {
                remindSeller(order, minutes, deadline);
            } else {
                autoShip(order);
            }
        }
    }

    /** 到达时限仍未发货：系统按模拟物流代为发货 */
    private void autoShip(Order order) {
        Map<String, String> waybill = logisticsSimulator.createWaybill();
        LocalDateTime now = LocalDateTime.now();
        int updated = orderMapper.update(null, new UpdateWrapper<Order>()
                .eq("id", order.getId())
                .eq("status", 1)
                .set("status", 2)
                .set("ship_type", 1)
                .set("ship_company", waybill.get("shipCompany"))
                .set("ship_no", waybill.get("shipNo"))
                .set("ship_time", now));
        if (updated == 0) {
            return; // 卖家已手动发货
        }
        order.setStatus(2);
        order.setShipCompany(waybill.get("shipCompany"));
        order.setShipNo(waybill.get("shipNo"));
        orderNoticeService.notifyOrderEvent(order, "系统已自动发货（" + waybill.get("shipCompany") + " "
                + waybill.get("shipNo") + "），请注意查收");
        log.info("order auto-shipped: orderId={}, orderNo={}", order.getId(), order.getOrderNo());
    }

    /** 时限过半仍未发货：提醒卖家一次（Redis 键有效期 = 剩余时间） */
    private void remindSeller(Order order, int minutes, LocalDateTime deadline) {
        String key = "order:ship-remind:" + order.getId();
        Long remainSeconds = Duration.between(LocalDateTime.now(), deadline).getSeconds();
        if (remainSeconds <= 0) {
            return;
        }
        Boolean first = redisTemplate.opsForValue().setIfAbsent(key, "1", Duration.ofSeconds(remainSeconds));
        if (Boolean.TRUE.equals(first)) {
            orderNoticeService.notifySeller(order, "买家已付款，系统将在 " + minutes + " 分钟后自动发货，请及时处理");
        }
    }
}
