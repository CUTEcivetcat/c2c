package com.c2c.order.service;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 模拟物流公司系统（教学/演示用，不对接真实快递）。
 *
 * <p>职责：① 按快递公司编码规则生成运单（公司 + 运单号）；
 * ② 根据发货后经过的时间推导物流轨迹节点（揽收 → 运输 → 派送 → 签收）。</p>
 *
 * @author wzh
 */
@Component
public class LogisticsSimulator {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /** 快递公司 → 单号前缀 + 数字位数 */
    private static final Object[][] COMPANIES = {
            {"顺丰速运", "SF", 13},
            {"中通快递", "ZT", 12},
            {"圆通速递", "YT", 13},
            {"韵达快递", "YD", 13},
            {"京东物流", "JD", 12},
            {"极兔速递", "JT", 14}
    };

    /** 随机生成一组运单 */
    public Map<String, String> createWaybill() {
        Object[] c = COMPANIES[RANDOM.nextInt(COMPANIES.length)];
        StringBuilder no = new StringBuilder((String) c[1]);
        for (int i = 0; i < (Integer) c[2]; i++) {
            no.append(RANDOM.nextInt(10));
        }
        Map<String, String> waybill = new LinkedHashMap<>();
        waybill.put("shipCompany", (String) c[0]);
        waybill.put("shipNo", no.toString());
        return waybill;
    }

    /**
     * 物流轨迹：以发货时间为起点按固定间隔推进，只返回已到达的节点；
     * 已收货的订单补上签收节点并使用真实收货时间。
     */
    public List<Map<String, Object>> trace(LocalDateTime shipTime, LocalDateTime receiveTime, String company, String shipNo) {
        List<Map<String, Object>> list = new ArrayList<>();
        if (shipTime == null) {
            return list;
        }
        LocalDateTime now = LocalDateTime.now();
        Object[][] nodes = {
                {shipTime, "已揽收", "快递员已取件，" + company + "已揽收（运单号 " + shipNo + "）"},
                {shipTime.plusHours(6), "运输中", "包裹已到达转运中心，正在发往目的地"},
                {shipTime.plusHours(22), "运输中", "包裹已到达目的地城市分拨中心"},
                {shipTime.plusHours(46), "派送中", "快递员正在派送，请保持电话畅通"},
                {shipTime.plusHours(50), "已签收", "包裹已签收，感谢使用青禾集市"}
        };
        for (Object[] n : nodes) {
            LocalDateTime t = (LocalDateTime) n[0];
            boolean signed = "已签收".equals(n[1]);
            if (signed && receiveTime != null) {
                t = receiveTime;
            }
            if (t.isAfter(now) && !(signed && receiveTime != null)) {
                break;
            }
            Map<String, Object> node = new LinkedHashMap<>();
            node.put("time", t.format(TIME));
            node.put("status", n[1]);
            node.put("desc", n[2]);
            list.add(node);
        }
        return list;
    }
}
