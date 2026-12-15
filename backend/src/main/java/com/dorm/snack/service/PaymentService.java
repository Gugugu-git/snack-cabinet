package com.dorm.snack.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.dorm.snack.common.BizException;
import com.dorm.snack.entity.BizOrder;
import com.dorm.snack.entity.OrderItem;
import com.dorm.snack.entity.PayNotifyLog;
import com.dorm.snack.entity.Payment;
import com.dorm.snack.mapper.BizOrderMapper;
import com.dorm.snack.mapper.OrderItemMapper;
import com.dorm.snack.mapper.PayNotifyLogMapper;
import com.dorm.snack.mapper.PaymentMapper;
import com.dorm.snack.security.LoginUser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Mock 微信支付网关。接口契约（下单、回调、验签、解密、幂等、状态机）对齐微信支付 APIv3，
 * 但使用 Mock 商户号 + HMAC 签名，不产生真实交易，也不伪造真实微信交易号。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentMapper paymentMapper;
    private final BizOrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final PayNotifyLogMapper notifyLogMapper;
    private final OrderService orderService;
    private final PayTxService payTxService;
    private final StockService stockService;
    private final NotificationService notificationService;
    private final PaySignUtil paySignUtil;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;

    @Value("${app.pay.app-id}")
    private String appId;
    @Value("${app.pay.mch-id}")
    private String mchId;
    @Value("${app.pay.notify-url}")
    private String notifyUrl;

    /**
     * 统一下单（JSAPI）：返回模拟的 prepay_id 与支付参数。
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> prepay(LoginUser user, String orderNo) {
        BizOrder order = orderService.requireOrder(orderNo);
        if (!order.getUserId().equals(user.getId())) {
            throw new BizException(403, "无权支付该订单");
        }
        if (!"PENDING_PAYMENT".equals(order.getStatus())) {
            throw new BizException("订单当前状态为 " + order.getStatus() + "，无法发起支付");
        }
        if (order.getExpireAt() != null && order.getExpireAt().isBefore(LocalDateTime.now())) {
            orderMapper.update(null, new LambdaUpdateWrapper<BizOrder>()
                    .eq(BizOrder::getId, order.getId())
                    .set(BizOrder::getStatus, "CLOSED"));
            throw new BizException("订单已超时关闭，请重新下单");
        }
        Payment payment = paymentMapper.selectOne(new LambdaQueryWrapper<Payment>()
                .eq(Payment::getOrderId, order.getId())
                .in(Payment::getStatus, "NOTPAY", "PAYING")
                .orderByDesc(Payment::getId)
                .last("LIMIT 1"));
        if (payment == null) {
            payment = new Payment();
            payment.setPaymentNo("PAY" + orderNo);
            payment.setOrderId(order.getId());
            payment.setOrderNo(orderNo);
            payment.setChannel("WECHAT_MOCK");
            payment.setOutTradeNo(orderNo);
            payment.setAmount(order.getTotalAmount());
            payment.setStatus("NOTPAY");
            payment.setCreatedAt(LocalDateTime.now());
            payment.setUpdatedAt(LocalDateTime.now());
            paymentMapper.insert(payment);
        }
        String prepayId = "mock_prepay_" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        payment.setPrepayId(prepayId);
        payment.setStatus("PAYING");
        paymentMapper.updateById(payment);

        String timeStamp = String.valueOf(System.currentTimeMillis() / 1000);
        String nonce = paySignUtil.nonce();
        ObjectNode signBody = objectMapper.createObjectNode();
        signBody.put("appid", appId);
        signBody.put("mchid", mchId);
        signBody.put("out_trade_no", orderNo);
        signBody.put("prepay_id", prepayId);
        signBody.putObject("amount").put("total", yuanToFen(order.getTotalAmount()));
        String paySign = paySignUtil.sign(timeStamp, nonce, signBody.toString());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("paymentNo", payment.getPaymentNo());
        result.put("appId", appId);
        result.put("timeStamp", timeStamp);
        result.put("nonceStr", nonce);
        result.put("package", "prepay_id=" + prepayId);
        result.put("signType", "HMAC-SHA256(Mock)");
        result.put("paySign", paySign);
        result.put("outTradeNo", orderNo);
        result.put("amountFen", yuanToFen(order.getTotalAmount()));
        result.put("expireAt", order.getExpireAt());
        return result;
    }

    /**
     * 模拟用户在微信收银台完成支付：构造 v3 风格回调并请求本地回调接口，
     * 从而真实走一遍「验签 -> 解密 -> 幂等 -> 状态机 -> 扣库存」链路。
     */
    public Map<String, Object> mockPay(String paymentNo) {
        Payment payment = paymentMapper.selectOne(new LambdaQueryWrapper<Payment>()
                .eq(Payment::getPaymentNo, paymentNo));
        if (payment == null) {
            throw new BizException(404, "支付单不存在");
        }
        if ("SUCCESS".equals(payment.getStatus())) {
            BizOrder paidOrder = orderMapper.selectOne(new LambdaQueryWrapper<BizOrder>()
                    .eq(BizOrder::getOrderNo, payment.getOrderNo()));
            Map<String, Object> res = new HashMap<>();
            res.put("status", "SUCCESS");
            res.put("alreadyPaid", true);
            res.put("pickupCode", paidOrder == null ? null : paidOrder.getPickupCode());
            return res;
        }
        BizOrder order = orderService.requireOrder(payment.getOrderNo());
        if (!"PENDING_PAYMENT".equals(order.getStatus())) {
            throw new BizException("订单状态为 " + order.getStatus() + "，无法支付");
        }

        String transactionId = "MOCK_TXN" + System.currentTimeMillis()
                + ThreadLocalRandom.current().nextInt(100, 999);
        String successTime = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"))
                + "+08:00";

        ObjectNode resource = objectMapper.createObjectNode();
        resource.put("mchid", mchId);
        resource.put("appid", appId);
        resource.put("out_trade_no", payment.getOutTradeNo());
        resource.put("transaction_id", transactionId);
        resource.put("trade_type", "JSAPI");
        resource.put("trade_state", "SUCCESS");
        resource.put("trade_state_desc", "支付成功");
        resource.put("success_time", successTime);
        resource.putObject("payer").put("openid", "mock_openid_" + order.getUserId());
        ObjectNode amount = resource.putObject("amount");
        amount.put("total", yuanToFen(payment.getAmount()));
        amount.put("payer_total", yuanToFen(payment.getAmount()));
        amount.put("currency", "CNY");

        String[] encrypted = paySignUtil.encryptResource(resource.toString()).split("\\|");
        ObjectNode body = objectMapper.createObjectNode();
        body.put("id", "NOTIFY-" + UUID.randomUUID().toString().replace("-", "").substring(0, 20));
        body.put("create_time", LocalDateTime.now().toString());
        body.put("event_type", "TRANSACTION.SUCCESS");
        body.put("resource_type", "encrypt-resource");
        body.put("summary", "支付成功");
        ObjectNode res = body.putObject("resource");
        res.put("original_type", "transaction");
        res.put("algorithm", "AEAD_AES_256_GCM");
        res.put("ciphertext", encrypted[0]);
        res.put("associated_data", "transaction");
        res.put("nonce", encrypted[1]);
        String bodyText = body.toString();

        String timestamp = String.valueOf(System.currentTimeMillis() / 1000);
        String nonce = paySignUtil.nonce();
        String signature = paySignUtil.sign(timestamp, nonce, bodyText);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.add("Wechatpay-Timestamp", timestamp);
        headers.add("Wechatpay-Nonce", nonce);
        headers.add("Wechatpay-Signature", signature);
        headers.add("Wechatpay-Serial", "MOCK-CERT-2026");

        ResponseEntity<String> response = restTemplate.postForEntity(
                notifyUrl, new HttpEntity<>(bodyText, headers), String.class);
        if (!response.getStatusCode().is2xxSuccessful()) {
            throw new BizException("模拟支付回调失败：" + response.getBody());
        }
        log.info("模拟支付完成：paymentNo={}, transactionId={}", paymentNo, transactionId);
        Map<String, Object> result = new HashMap<>();
        result.put("status", "SUCCESS");
        result.put("transactionId", transactionId);
        result.put("callback", response.getBody());
        return result;
    }

    /**
     * 支付回调：验签 -> 解密 -> 幂等落库 -> 扣库存 -> 更新订单/支付单。
     */
    public Map<String, String> notify(String timestamp, String nonce, String signature, String body) {
        String fail = "FAIL";
        try {
            long ts = Long.parseLong(timestamp);
            if (Math.abs(System.currentTimeMillis() / 1000 - ts) > 300) {
                return Map.of("code", fail, "message", "时间戳过期");
            }
            if (!paySignUtil.verify(timestamp, nonce, body, signature)) {
                log.warn("回调验签失败: out_trade_no 未知");
                return Map.of("code", fail, "message", "签名验证失败");
            }
            JsonNode root = objectMapper.readTree(body);
            String notifyId = root.path("id").asText();
            String eventType = root.path("event_type").asText();
            JsonNode resourceNode = root.path("resource");
            String plain = paySignUtil.decryptResource(
                    resourceNode.path("ciphertext").asText(),
                    resourceNode.path("nonce").asText(),
                    resourceNode.path("associated_data").asText());
            JsonNode tx = objectMapper.readTree(plain);
            String outTradeNo = tx.path("out_trade_no").asText();

            PayNotifyLog logRow = new PayNotifyLog();
            logRow.setNotifyId(notifyId);
            logRow.setEventType(eventType);
            logRow.setOutTradeNo(outTradeNo);
            logRow.setVerified(1);
            logRow.setBody(plain);
            logRow.setCreatedAt(LocalDateTime.now());
            try {
                notifyLogMapper.insert(logRow);
            } catch (DuplicateKeyException e) {
                log.info("重复回调已忽略: notifyId={}", notifyId);
                return Map.of("code", "SUCCESS", "message", "成功");
            }

            Payment payment = paymentMapper.selectOne(new LambdaQueryWrapper<Payment>()
                    .eq(Payment::getOutTradeNo, outTradeNo));
            if (payment == null) {
                return Map.of("code", fail, "message", "支付单不存在");
            }
            if ("SUCCESS".equals(payment.getStatus())) {
                return Map.of("code", "SUCCESS", "message", "成功");
            }
            int paidFen = tx.path("amount").path("total").asInt();
            if (paidFen != yuanToFen(payment.getAmount())) {
                log.error("回调金额不一致：回调 {} 分，支付单 {} 分", paidFen, yuanToFen(payment.getAmount()));
                return Map.of("code", fail, "message", "金额不一致");
            }
            if (!"SUCCESS".equals(tx.path("trade_state").asText())) {
                return Map.of("code", "SUCCESS", "message", "非成功状态，忽略");
            }
            String transactionId = tx.path("transaction_id").asText();

            List<OrderItem> items = orderItemMapper.selectList(
                    new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, payment.getOrderId()));
            List<OrderItem> deducted = new ArrayList<>();
            boolean enough = true;
            for (OrderItem item : items) {
                if (!stockService.preDeduct(item.getProductId(), item.getQuantity())) {
                    enough = false;
                    break;
                }
                deducted.add(item);
            }
            if (!enough) {
                deducted.forEach(i -> stockService.restoreRedis(i.getProductId(), i.getQuantity()));
                payTxService.markStockFailed(payment.getId(), "支付时库存不足，已自动退款");
                notificationService.toUser(orderOwner(payment),
                        "ORDER", "支付成功但库存不足",
                        "订单 " + outTradeNo + " 因库存不足已自动退款，请重新下单。", "ORDER", payment.getOrderId());
                return Map.of("code", "SUCCESS", "message", "库存不足，已退款");
            }

            BizOrder paidOrder;
            try {
                paidOrder = payTxService.markPaid(payment.getId(), transactionId);
            } catch (Exception e) {
                deducted.forEach(i -> stockService.restoreRedis(i.getProductId(), i.getQuantity()));
                if (e instanceof BizException || e instanceof IllegalStateException) {
                    payTxService.markStockFailed(payment.getId(), "扣减库存失败，已自动退款");
                    log.warn("支付回调库存处理失败，已补偿：{}", e.getMessage());
                    return Map.of("code", "SUCCESS", "message", "库存不足，已退款");
                }
                throw e;
            }
            if (paidOrder == null) {
                deducted.forEach(i -> stockService.restoreRedis(i.getProductId(), i.getQuantity()));
                return Map.of("code", "SUCCESS", "message", "成功");
            }
            notificationService.toUser(paidOrder.getUserId(), "ORDER", "支付成功",
                    "订单 " + paidOrder.getOrderNo() + " 支付成功，出货码 " + paidOrder.getPickupCode()
                            + "，请到柜机取货。", "ORDER", paidOrder.getId());
            return Map.of("code", "SUCCESS", "message", "成功");
        } catch (Exception e) {
            log.error("支付回调处理异常", e);
            return Map.of("code", fail, "message", "系统异常");
        }
    }

    public Payment queryByOrder(String orderNo) {
        return paymentMapper.selectOne(new LambdaQueryWrapper<Payment>()
                .eq(Payment::getOrderNo, orderNo).orderByDesc(Payment::getId).last("LIMIT 1"));
    }

    public Payment queryByPaymentNo(String paymentNo) {
        Payment payment = paymentMapper.selectOne(new LambdaQueryWrapper<Payment>()
                .eq(Payment::getPaymentNo, paymentNo));
        if (payment == null) {
            throw new BizException(404, "支付单不存在");
        }
        return payment;
    }

    private Long orderOwner(Payment payment) {
        BizOrder order = orderMapper.selectById(payment.getOrderId());
        return order == null ? null : order.getUserId();
    }

    private int yuanToFen(BigDecimal yuan) {
        return yuan.multiply(BigDecimal.valueOf(100)).setScale(0, java.math.RoundingMode.HALF_UP).intValue();
    }
}
