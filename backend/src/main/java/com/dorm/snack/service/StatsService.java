package com.dorm.snack.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dorm.snack.entity.BizOrder;
import com.dorm.snack.entity.Product;
import com.dorm.snack.entity.User;
import com.dorm.snack.mapper.BizOrderMapper;
import com.dorm.snack.mapper.ProductMapper;
import com.dorm.snack.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class StatsService {

    private final BizOrderMapper orderMapper;
    private final ProductMapper productMapper;
    private final UserMapper userMapper;

    public Map<String, Object> dashboard() {
        LocalDate today = LocalDate.now();
        LocalDateTime dayStart = today.atStartOfDay();
        LocalDateTime dayEnd = today.plusDays(1).atStartOfDay();
        LocalDateTime monthStart = today.withDayOfMonth(1).atStartOfDay();
        LocalDateTime monthEnd = today.plusMonths(1).withDayOfMonth(1).atStartOfDay();

        BigDecimal todayAmount = nz(orderMapper.sumPaidAmount(dayStart, dayEnd));
        long todayOrders = orderMapper.countPaid(dayStart, dayEnd);
        BigDecimal monthAmount = nz(orderMapper.sumPaidAmount(monthStart, monthEnd));
        long monthOrders = orderMapper.countPaid(monthStart, monthEnd);
        BigDecimal avg = monthOrders == 0 ? BigDecimal.ZERO
                : monthAmount.divide(BigDecimal.valueOf(monthOrders), 2, RoundingMode.HALF_UP);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("todayAmount", todayAmount);
        data.put("todayOrders", todayOrders);
        data.put("monthAmount", monthAmount);
        data.put("monthOrders", monthOrders);
        data.put("avgOrderAmount", avg);
        data.put("productCount", productMapper.selectCount(new LambdaQueryWrapper<Product>().eq(Product::getDeleted, 0)));
        data.put("lowStockCount", productMapper.selectLowStock().size());
        data.put("userCount", userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getDeleted, 0)));
        data.put("pendingPickup", orderMapper.selectCount(new LambdaQueryWrapper<BizOrder>().eq(BizOrder::getStatus, "PAID")));
        data.put("trend", trend(14));
        data.put("topProducts", topProducts(7, 5));
        data.put("hourly", hourly(30));
        data.put("statusDistribution", statusDistribution());
        return data;
    }

    public List<Map<String, Object>> trend(int days) {
        LocalDate today = LocalDate.now();
        LocalDate from = today.minusDays(days - 1L);
        List<Map<String, Object>> rows = orderMapper.dailyTrend(from.atStartOfDay());
        Map<String, Map<String, Object>> byDate = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            byDate.put(String.valueOf(row.get("date")), row);
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 0; i < days; i++) {
            LocalDate d = from.plusDays(i);
            String key = d.toString();
            Map<String, Object> row = byDate.get(key);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", key);
            item.put("amount", row == null ? BigDecimal.ZERO : row.get("amount"));
            item.put("orders", row == null ? 0 : row.get("orders"));
            result.add(item);
        }
        return result;
    }

    public List<Map<String, Object>> topProducts(int days, int limit) {
        LocalDate today = LocalDate.now();
        LocalDateTime from = today.minusDays(days - 1L).atStartOfDay();
        LocalDateTime to = today.plusDays(1).atStartOfDay();
        return orderMapper.topProducts(from, to, limit);
    }

    public List<Map<String, Object>> hourly(int days) {
        LocalDateTime from = LocalDate.now().minusDays(days - 1L).atStartOfDay();
        return orderMapper.hourlyTrend(from);
    }

    public List<Map<String, Object>> monthly(int months) {
        LocalDateTime from = LocalDate.now().withDayOfMonth(1).minusMonths(months - 1L).atStartOfDay();
        return orderMapper.monthlyTrend(from);
    }

    private List<Map<String, Object>> statusDistribution() {
        List<Map<String, Object>> list = new ArrayList<>();
        String[][] defs = {{"PENDING_PAYMENT", "待支付"}, {"PAID", "待取货"}, {"COMPLETED", "已完成"},
                {"CLOSED", "已关闭"}, {"CANCELLED", "已取消"}, {"STOCK_FAILED", "库存不足退款"}};
        for (String[] def : defs) {
            long count = orderMapper.selectCount(new LambdaQueryWrapper<BizOrder>().eq(BizOrder::getStatus, def[0]));
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("status", def[0]);
            m.put("label", def[1]);
            m.put("count", count);
            list.add(m);
        }
        return list;
    }

    public Map<String, Object> realtime() {
        LocalDateTime start = LocalDate.now().atStartOfDay();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("todayAmount", nz(orderMapper.sumPaidAmount(start, LocalDateTime.now().plusMinutes(1))));
        m.put("todayOrders", orderMapper.countPaid(start, LocalDateTime.now().plusMinutes(1)));
        m.put("lowStockCount", productMapper.selectLowStock().size());
        return m;
    }

    private BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
