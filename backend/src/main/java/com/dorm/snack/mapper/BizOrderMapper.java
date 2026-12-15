package com.dorm.snack.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dorm.snack.entity.BizOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface BizOrderMapper extends BaseMapper<BizOrder> {

    String PAID_STATUS = "('PAID','COMPLETED')";

    @Select("SELECT IFNULL(SUM(total_amount),0) FROM biz_order WHERE status IN " + PAID_STATUS +
            " AND pay_time >= #{start} AND pay_time < #{end}")
    BigDecimal sumPaidAmount(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Select("SELECT COUNT(*) FROM biz_order WHERE status IN " + PAID_STATUS +
            " AND pay_time >= #{start} AND pay_time < #{end}")
    long countPaid(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Select("SELECT DATE_FORMAT(pay_time, '%Y-%m-%d') AS date, SUM(total_amount) AS amount, COUNT(*) AS orders " +
            "FROM biz_order WHERE status IN " + PAID_STATUS + " AND pay_time >= #{start} " +
            "GROUP BY DATE_FORMAT(pay_time, '%Y-%m-%d') ORDER BY date")
    List<Map<String, Object>> dailyTrend(@Param("start") LocalDateTime start);

    @Select("SELECT DATE_FORMAT(pay_time, '%Y-%m') AS month, SUM(total_amount) AS amount, COUNT(*) AS orders " +
            "FROM biz_order WHERE status IN " + PAID_STATUS + " AND pay_time >= #{start} " +
            "GROUP BY DATE_FORMAT(pay_time, '%Y-%m') ORDER BY month")
    List<Map<String, Object>> monthlyTrend(@Param("start") LocalDateTime start);

    @Select("SELECT p.id AS productId, p.name AS name, SUM(i.quantity) AS quantity, SUM(i.amount) AS amount " +
            "FROM order_item i JOIN biz_order o ON o.id = i.order_id JOIN product p ON p.id = i.product_id " +
            "WHERE o.status IN " + PAID_STATUS + " AND o.pay_time >= #{start} AND o.pay_time < #{end} " +
            "GROUP BY p.id, p.name ORDER BY quantity DESC LIMIT #{limit}")
    List<Map<String, Object>> topProducts(@Param("start") LocalDateTime start,
                                          @Param("end") LocalDateTime end,
                                          @Param("limit") int limit);

    @Select("SELECT IFNULL(SUM(i.amount),0) AS revenue, IFNULL(SUM(i.cost_price * i.quantity),0) AS cost, " +
            "COUNT(DISTINCT o.id) AS orders FROM order_item i JOIN biz_order o ON o.id = i.order_id " +
            "WHERE o.dorm_id = #{dormId} AND o.status IN " + PAID_STATUS +
            " AND o.pay_time >= #{start} AND o.pay_time < #{end}")
    Map<String, Object> periodSummary(@Param("dormId") Long dormId,
                                      @Param("start") LocalDateTime start,
                                      @Param("end") LocalDateTime end);

    @Select("SELECT i.product_id AS productId, DATE_FORMAT(o.pay_time, '%Y-%m-%d') AS day, SUM(i.quantity) AS qty " +
            "FROM order_item i JOIN biz_order o ON o.id = i.order_id " +
            "WHERE o.status IN " + PAID_STATUS + " AND o.pay_time >= #{start} " +
            "GROUP BY i.product_id, DATE_FORMAT(o.pay_time, '%Y-%m-%d')")
    List<Map<String, Object>> dailyProductSales(@Param("start") LocalDateTime start);

    @Select("SELECT DATE_FORMAT(pay_time, '%H') AS hour, COUNT(*) AS orders, SUM(total_amount) AS amount " +
            "FROM biz_order WHERE status IN " + PAID_STATUS + " AND pay_time >= #{start} " +
            "GROUP BY DATE_FORMAT(pay_time, '%H') ORDER BY hour")
    List<Map<String, Object>> hourlyTrend(@Param("start") LocalDateTime start);
}
