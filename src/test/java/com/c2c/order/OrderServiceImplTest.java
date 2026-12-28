package com.c2c.order;

import com.c2c.common.exception.BusinessException;
import com.c2c.common.infra.TestLog;
import com.c2c.common.lock.RedisLock;
import com.c2c.order.entity.Order;
import com.c2c.order.delegate.ProductDelegate;
import com.c2c.order.delegate.UserDelegate;
import com.c2c.order.mapper.OrderMapper;
import com.c2c.order.mq.OrderEventPublisher;
import com.c2c.order.service.OrderNoticeService;
import com.c2c.order.service.impl.OrderServiceImpl;
import com.c2c.wallet.service.WalletService;
import com.c2c.coupon.service.CouponService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 订单状态机单元测试（M2：支付改托管后的真实流转）。
 *
 * <p>状态机：0 待支付 --pay--> 1 已支付(escrow) --ship(卖家)--> 2 已发货 --receive(买家)--> 4 已完成(打款卖家)
 * 取消：0 直接取消 / 1 退款取消，均恢复商品在售。</p>
 */
@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock
    private OrderMapper orderMapper;
    @Mock
    private ProductDelegate productDelegate;
    @Mock
    private UserDelegate userDelegate;
    @Mock
    private OrderEventPublisher eventPublisher;
    @Mock
    private OrderNoticeService orderNoticeService;
    @Mock
    private WalletService walletService;
    @Mock
    private CouponService couponService;
    @Mock
    private com.fasterxml.jackson.databind.ObjectMapper objectMapper;
    @Mock
    private RedisLock redisLock;
    @Mock
    private com.c2c.order.service.LogisticsSimulator logisticsSimulator;
    @Mock
    private com.c2c.system.service.SysConfigService sysConfigService;

    @InjectMocks
    private OrderServiceImpl orderService;

    @BeforeEach
    void setUpLock() {
        // 单测默认加锁成功，聚焦状态机流转；锁竞争分支不在此覆盖。lenient：不走锁的用例不视为多余 stub
        lenient().when(redisLock.tryLock(anyString(), anyString(), any(Duration.class))).thenReturn(true);
    }

    /** 已完成订单：买家=2，卖家=1 */
    private Order orderWithStatus(int status) {
        Order order = new Order();
        order.setId(1L);
        order.setOrderNo("202610310000000001");
        order.setBuyerId(2L);
        order.setSellerId(1L);
        order.setProductId(9L);
        order.setTotalAmount(new BigDecimal("100.00"));
        order.setStatus(status);
        return order;
    }

    @Test
    void pay_status0_deductsIntoEscrow() {
        TestLog.log("[测试] 支付：status=0 → 扣款进入平台托管(status=1, escrow=总额)，不打款卖家");
        Order order = orderWithStatus(0);
        when(orderMapper.selectById(1L)).thenReturn(order);

        orderService.pay(1L, 2L);

        verify(walletService).deductBalance(eq(2L), eq(new BigDecimal("100.00")), eq(1L), contains("订单支付"));
        assertEquals(1, order.getStatus(), "支付后应为 1 已支付(托管)");
        assertEquals(new BigDecimal("100.00"), order.getEscrow(), "托管金应等于订单总额");
        verify(orderMapper).updateById(order);
        verify(walletService, never()).receive(any(), any(), any(), any());
        verify(productDelegate, never()).updateStatus(any(), any());
    }

    @Test
    void pay_triggersOrderNotice() {
        TestLog.log("[测试] 支付：应触发订单系统通知（G4，给买卖双方发灰条消息）");
        Order order = orderWithStatus(0);
        when(orderMapper.selectById(1L)).thenReturn(order);

        orderService.pay(1L, 2L);

        verify(orderNoticeService).notifyOrderEvent(order, "订单已支付，等待卖家发货");
    }

    @Test
    void pay_wrongStatus_throws() {
        TestLog.log("[测试] 支付：非待支付状态(status=1)重复支付应被拒绝，且不发生扣款");
        Order order = orderWithStatus(1);
        when(orderMapper.selectById(1L)).thenReturn(order);

        assertThrows(BusinessException.class, () -> orderService.pay(1L, 2L));
        verify(walletService, never()).deductBalance(any(), any(), any(), any());
    }

    @Test
    void ship_status1_transitionsTo2() {
        TestLog.log("[测试] 发货：卖家在已支付(status=1)状态发货 → status=2，记录物流单号");
        Order order = orderWithStatus(1);
        when(orderMapper.selectById(1L)).thenReturn(order);

        orderService.ship(1L, 1L, "顺丰", "SF123");

        assertEquals(2, order.getStatus());
        assertEquals("SF123", order.getShipNo());
        verify(orderMapper).updateById(order);
    }

    @Test
    void ship_wrongStatus_throws() {
        TestLog.log("[测试] 发货：未支付(status=0)订单不允许发货");
        Order order = orderWithStatus(0);
        when(orderMapper.selectById(1L)).thenReturn(order);

        assertThrows(BusinessException.class, () -> orderService.ship(1L, 1L, "顺丰", "SF123"));
    }

    @Test
    void receive_status2_releasesEscrowToSeller() {
        TestLog.log("[测试] 收货：买家确认收货(status=2→4)，托管金打款卖家，商品标记已售");
        Order order = orderWithStatus(2);
        order.setEscrow(new BigDecimal("100.00"));
        when(orderMapper.selectById(1L)).thenReturn(order);

        orderService.receive(1L, 2L);

        verify(walletService).receive(eq(1L), eq(new BigDecimal("100.00")), eq(1L), contains("订单收款"));
        assertEquals(4, order.getStatus(), "收货后应为 4 已完成");
        assertNull(order.getEscrow());
        verify(productDelegate).updateStatus(9L, 3); // ProductStatus.SOLD=3
    }

    @Test
    void cancel_unpaid_restoresProductWithoutRefund() {
        TestLog.log("[测试] 取消：未支付(status=0)直接取消，不退款，商品恢复在售");
        Order order = orderWithStatus(0);
        when(orderMapper.selectById(1L)).thenReturn(order);
        when(orderMapper.update(isNull(), any())).thenReturn(1);

        orderService.cancel(1L, 2L, "不想买了");

        verify(walletService, never()).refund(any(), any(), any(), any());
        verify(orderMapper).update(isNull(), any());
        verify(productDelegate).updateStatus(9L, 1);
    }

    @Test
    void cancel_paid_refundsBuyer() {
        TestLog.log("[测试] 取消：已支付(status=1)先全额退款买家再取消，商品恢复在售");
        Order order = orderWithStatus(1);
        order.setEscrow(new BigDecimal("100.00"));
        when(orderMapper.selectById(1L)).thenReturn(order);
        when(orderMapper.update(isNull(), any())).thenReturn(1);

        orderService.cancel(1L, 2L, "协商取消");

        verify(orderMapper).update(isNull(), any());
        verify(walletService).refund(eq(2L), eq(new BigDecimal("100.00")), eq(1L), contains("订单退款"));
        verify(productDelegate).updateStatus(9L, 1);
    }

    @Test
    void cancel_lostRace_throwsAndDoesNothing() {
        TestLog.log("[测试] 取消并发：条件更新失败(被支付抢占)时抛异常，不退款不改商品");
        Order order = orderWithStatus(0);
        when(orderMapper.selectById(1L)).thenReturn(order);
        when(orderMapper.update(isNull(), any())).thenReturn(0);

        assertThrows(BusinessException.class, () -> orderService.cancel(1L, 2L, "取消"));

        verify(walletService, never()).refund(any(), any(), any(), any());
        verify(productDelegate, never()).updateStatus(any(), any());
    }

    @Test
    void cancel_shippedOrder_throws() {
        TestLog.log("[测试] 取消：已发货(status=2)订单不允许取消（需走售后流程）");
        Order order = orderWithStatus(2);
        when(orderMapper.selectById(1L)).thenReturn(order);

        assertThrows(BusinessException.class, () -> orderService.cancel(1L, 2L, "取消"));
        verify(walletService, never()).refund(any(), any(), any(), any());
    }

    @Test
    void cancel_notParticipant_throws() {
        TestLog.log("[测试] 取消：非买卖双方(路人)取消订单应被拒绝");
        Order order = orderWithStatus(0);
        when(orderMapper.selectById(1L)).thenReturn(order);

        assertThrows(BusinessException.class, () -> orderService.cancel(1L, 999L, "取消"));
    }
}
