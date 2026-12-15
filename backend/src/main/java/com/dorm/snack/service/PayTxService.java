package com.dorm.snack.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.dorm.snack.entity.BizOrder;
import com.dorm.snack.entity.OrderItem;
import com.dorm.snack.entity.Payment;
import com.dorm.snack.entity.Product;
import com.dorm.snack.mapper.BizOrderMapper;
import com.dorm.snack.mapper.OrderItemMapper;
import com.dorm.snack.mapper.PaymentMapper;
import com.dorm.snack.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 支付状态落地事务：库存扣减、支付单、订单状态在同一数据库事务内完成。
 * 独立成 Bean，避免同类内部调用导致 @Transactional 失效。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PayTxService {

    private final PaymentMapper paymentMapper;
    private final BizOrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final ProductMapper productMapper;
    private final StockService stockService;

    /**
     * 支付成功落地：逐项扣减库存 -> 支付单置 SUCCESS -> 订单置 PAID 并生成出货码。
     * 任一步失败都会回滚，由调用方按「库存不足」处理并模拟退款。
     */
    @Transactional(rollbackFor = Exception.class)
    public BizOrder markPaid(Long paymentId, String transactionId) {
        Payment payment = paymentMapper.selectById(paymentId);
        if (payment == null) {
            throw new IllegalStateException("支付单不存在");
        }
        if ("SUCCESS".equals(payment.getStatus())) {
            return null;
        }
        BizOrder order = orderMapper.selectOne(new LambdaQueryWrapper<BizOrder>()
                .eq(BizOrder::getOrderNo, payment.getOrderNo()));
        if (order == null) {
            throw new IllegalStateException("订单不存在");
        }
        if (!"PENDING_PAYMENT".equals(order.getStatus())) {
            throw new IllegalStateException("订单状态为 " + order.getStatus() + "，不可支付");
        }
        List<OrderItem> items = orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, order.getId()));
        for (OrderItem item : items) {
            Product product = productMapper.selectById(item.getProductId());
            if (product == null) {
                throw new IllegalStateException("商品已删除：" + item.getProductName());
            }
            stockService.deductInDb(product, item.getQuantity(), order.getOrderNo());
        }

        LocalDateTime now = LocalDateTime.now();
        paymentMapper.update(null, new LambdaUpdateWrapper<Payment>()
                .eq(Payment::getId, payment.getId())
                .set(Payment::getStatus, "SUCCESS")
                .set(Payment::getTransactionId, transactionId)
                .set(Payment::getPaidAt, now)
                .set(Payment::getUpdatedAt, now));

        String pickupCode = nextPickupCode();
        int rows = orderMapper.update(null, new LambdaUpdateWrapper<BizOrder>()
                .eq(BizOrder::getId, order.getId())
                .eq(BizOrder::getStatus, "PENDING_PAYMENT")
                .set(BizOrder::getStatus, "PAID")
                .set(BizOrder::getPayTime, now)
                .set(BizOrder::getPickupCode, pickupCode)
                .set(BizOrder::getVersion, order.getVersion() + 1)
                .set(BizOrder::getUpdatedAt, now));
        if (rows == 0) {
            throw new IllegalStateException("订单状态更新失败（并发冲突）");
        }
        log.info("支付成功落地：订单 {}，交易号 {}，出货码 {}", order.getOrderNo(), transactionId, pickupCode);
        return orderMapper.selectById(order.getId());
    }

    /**
     * 库存不足等异常场景：订单置 STOCK_FAILED，支付单模拟退款。
     */
    @Transactional(rollbackFor = Exception.class)
    public void markStockFailed(Long paymentId, String reason) {
        Payment payment = paymentMapper.selectById(paymentId);
        if (payment == null || "SUCCESS".equals(payment.getStatus())) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        paymentMapper.update(null, new LambdaUpdateWrapper<Payment>()
                .eq(Payment::getId, paymentId)
                .set(Payment::getStatus, "REFUND")
                .set(Payment::getUpdatedAt, now));
        orderMapper.update(null, new LambdaUpdateWrapper<BizOrder>()
                .eq(BizOrder::getOrderNo, payment.getOrderNo())
                .eq(BizOrder::getStatus, "PENDING_PAYMENT")
                .set(BizOrder::getStatus, "STOCK_FAILED")
                .set(BizOrder::getRemark, reason)
                .set(BizOrder::getUpdatedAt, now));
        log.warn("库存不足，订单 {} 已关闭并模拟退款：{}", payment.getOrderNo(), reason);
    }

    private String nextPickupCode() {
        for (int i = 0; i < 20; i++) {
            String code = String.valueOf(ThreadLocalRandom.current().nextInt(100000, 999999));
            Long count = orderMapper.selectCount(new LambdaQueryWrapper<BizOrder>()
                    .eq(BizOrder::getPickupCode, code)
                    .in(BizOrder::getStatus, "PAID", "COMPLETED"));
            if (count == null || count == 0) {
                return code;
            }
        }
        throw new IllegalStateException("出货码生成失败");
    }
}
