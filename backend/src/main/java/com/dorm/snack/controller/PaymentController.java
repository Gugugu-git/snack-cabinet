package com.dorm.snack.controller;

import com.dorm.snack.common.ApiResponse;
import com.dorm.snack.entity.Payment;
import com.dorm.snack.security.SecurityUtils;
import com.dorm.snack.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "06 支付", description = "Mock 微信支付：统一下单、模拟支付、回调验签")
@RestController
@RequestMapping("/api/pay")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @Operation(summary = "统一下单（返回模拟 prepay_id 与支付参数）")
    @PostMapping("/prepay")
    public ApiResponse<Map<String, Object>> prepay(@RequestBody Map<String, String> body) {
        return ApiResponse.ok(paymentService.prepay(SecurityUtils.current(), body.get("orderNo")));
    }

    @Operation(summary = "模拟支付（触发 v3 风格回调）")
    @PostMapping("/mock/{paymentNo}")
    public ApiResponse<Map<String, Object>> mockPay(@PathVariable String paymentNo) {
        return ApiResponse.ok("支付成功", paymentService.mockPay(paymentNo));
    }

    @Operation(summary = "支付回调（Mock 网关调用，验签+解密+幂等）")
    @PostMapping("/notify")
    public ResponseEntity<Map<String, String>> notify(
            @RequestHeader("Wechatpay-Timestamp") String timestamp,
            @RequestHeader("Wechatpay-Nonce") String nonce,
            @RequestHeader("Wechatpay-Signature") String signature,
            @RequestHeader(value = "Wechatpay-Serial", required = false) String serial,
            @RequestBody String body) {
        Map<String, String> result = paymentService.notify(timestamp, nonce, signature, body);
        if ("FAIL".equals(result.get("code"))) {
            return ResponseEntity.status(401).body(result);
        }
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "按订单号查询支付单")
    @GetMapping("/order/{orderNo}")
    public ApiResponse<Payment> queryByOrder(@PathVariable String orderNo) {
        return ApiResponse.ok(paymentService.queryByOrder(orderNo));
    }

    @Operation(summary = "按支付单号查询")
    @GetMapping("/{paymentNo}")
    public ApiResponse<Payment> query(@PathVariable String paymentNo) {
        return ApiResponse.ok(paymentService.queryByPaymentNo(paymentNo));
    }
}
