package com.dorm.snack.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dorm.snack.entity.Product;
import com.dorm.snack.mapper.BizOrderMapper;
import com.dorm.snack.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 补货建议：基于历史销量的移动平均 + 线性回归趋势，叠加安全库存与补货提前期。
 * 说明：规则透明可解释，便于课程报告阐述；不依赖外部大模型服务。
 */
@Service
@RequiredArgsConstructor
public class AiService {

    private final ProductMapper productMapper;
    private final BizOrderMapper orderMapper;

    public List<Map<String, Object>> suggestions(int days, int leadDays) {
        days = Math.max(days, 3);
        leadDays = Math.max(leadDays, 1);
        LocalDate today = LocalDate.now();
        List<LocalDate> dates = new ArrayList<>();
        for (int i = days - 1; i >= 0; i--) {
            dates.add(today.minusDays(i));
        }

        List<Map<String, Object>> rows = orderMapper.dailyProductSales(dates.get(0).atStartOfDay());
        Map<Long, Map<String, Integer>> salesByProduct = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Long pid = ((Number) row.get("productId")).longValue();
            String day = String.valueOf(row.get("day"));
            int qty = ((Number) row.get("qty")).intValue();
            salesByProduct.computeIfAbsent(pid, k -> new HashMap<>()).put(day, qty);
        }

        List<Product> products = productMapper.selectList(new LambdaQueryWrapper<Product>().eq(Product::getDeleted, 0));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Product p : products) {
            Map<String, Integer> dayMap = salesByProduct.getOrDefault(p.getId(), new HashMap<>());
            List<Double> series = new ArrayList<>();
            for (LocalDate d : dates) {
                series.add((double) dayMap.getOrDefault(d.toString(), 0));
            }
            double avg7 = average(series, Math.max(series.size() - 7, 0), series.size());
            double avg14 = average(series, 0, series.size());
            double slope = slope(series);
            double forecastDaily = Math.max(0, avg7 * 0.6 + avg14 * 0.4 + slope * 3);
            double forecast = forecastDaily * leadDays;
            double safety = 1.65 * std(series) * Math.sqrt(leadDays);
            int stock = p.getStock() == null ? 0 : p.getStock();
            int threshold = p.getStockThreshold() == null ? 5 : p.getStockThreshold();
            int suggested = (int) Math.ceil(forecast + safety - stock);
            suggested = Math.max(suggested, 0);
            if (suggested == 0 && stock <= threshold) {
                suggested = Math.max(threshold - stock, 1);
            }

            String level = stock <= threshold ? "HIGH" : (suggested >= 5 ? "MEDIUM" : "LOW");
            String reason = String.format(
                    "近7天日均销量 %.1f 件，%d 天日均 %.1f 件，线性回归趋势 %+.2f 件/天；按 %d 天补货周期与安全库存 %.1f 件测算，当前库存 %d 件（阈值 %d 件），建议补货 %d 件。",
                    avg7, days, avg14, slope, leadDays, safety, stock, threshold, suggested);

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("productId", p.getId());
            item.put("name", p.getName());
            item.put("imageUrl", p.getImageUrl());
            item.put("price", p.getPrice());
            item.put("stock", stock);
            item.put("stockThreshold", threshold);
            item.put("avg7", round(avg7));
            item.put("avg14", round(avg14));
            item.put("slope", round(slope));
            item.put("forecast7", round(forecast));
            item.put("safetyStock", round(safety));
            item.put("suggestedQty", suggested);
            item.put("level", level);
            item.put("reason", reason);
            result.add(item);
        }
        result.sort(Comparator.comparingInt(m -> -((Integer) m.get("suggestedQty"))));
        return result;
    }

    private double average(List<Double> series, int from, int to) {
        if (to <= from) {
            return 0;
        }
        double sum = 0;
        for (int i = from; i < to; i++) {
            sum += series.get(i);
        }
        return sum / (to - from);
    }

    /** 最小二乘线性回归斜率，x 为 0..n-1 */
    private double slope(List<Double> series) {
        int n = series.size();
        if (n < 2) {
            return 0;
        }
        double sumX = 0, sumY = 0, sumXY = 0, sumXX = 0;
        for (int i = 0; i < n; i++) {
            double x = i;
            double y = series.get(i);
            sumX += x;
            sumY += y;
            sumXY += x * y;
            sumXX += x * x;
        }
        double denom = n * sumXX - sumX * sumX;
        if (denom == 0) {
            return 0;
        }
        return (n * sumXY - sumX * sumY) / denom;
    }

    private double std(List<Double> series) {
        if (series.size() < 2) {
            return 0;
        }
        double mean = average(series, 0, series.size());
        double sum = 0;
        for (double v : series) {
            sum += Math.pow(v - mean, 2);
        }
        return Math.sqrt(sum / (series.size() - 1));
    }

    private BigDecimal round(double v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP);
    }
}
