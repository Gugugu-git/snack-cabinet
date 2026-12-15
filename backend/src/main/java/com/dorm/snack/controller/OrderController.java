package com.dorm.snack.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dorm.snack.common.ApiResponse;
import com.dorm.snack.dto.OrderCreateRequest;
import com.dorm.snack.entity.BizOrder;
import com.dorm.snack.security.LoginUser;
import com.dorm.snack.security.SecurityUtils;
import com.dorm.snack.service.OrderService;
import com.dorm.snack.vo.OrderDetailVO;
import com.dorm.snack.vo.OrderPreviewVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@Tag(name = "05 订单", description = "下单、订单查询、取货确认")
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @Operation(summary = "下单预览（金额由后端重算）")
    @PostMapping("/preview")
    public ApiResponse<OrderPreviewVO> preview(@Valid @RequestBody OrderCreateRequest req) {
        return ApiResponse.ok(orderService.preview(SecurityUtils.current(), req));
    }

    @Operation(summary = "创建订单")
    @PostMapping
    public ApiResponse<BizOrder> create(@Valid @RequestBody OrderCreateRequest req) {
        return ApiResponse.ok("下单成功", orderService.create(SecurityUtils.current(), req));
    }

    @Operation(summary = "我的订单")
    @GetMapping("/mine")
    public ApiResponse<Page<BizOrder>> mine(@RequestParam(defaultValue = "1") int page,
                                            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(orderService.myOrders(SecurityUtils.current(), page, size));
    }

    @Operation(summary = "订单详情（含出货码）")
    @GetMapping("/{orderNo}")
    public ApiResponse<OrderDetailVO> detail(@PathVariable String orderNo) {
        return ApiResponse.ok(orderService.detail(SecurityUtils.current(), orderNo));
    }

    @Operation(summary = "取消未支付订单")
    @PostMapping("/{orderNo}/cancel")
    public ApiResponse<Void> cancel(@PathVariable String orderNo) {
        orderService.cancel(SecurityUtils.current(), orderNo);
        return ApiResponse.ok("订单已取消", null);
    }

    @Operation(summary = "确认取货")
    @PostMapping("/{orderNo}/confirm")
    public ApiResponse<BizOrder> confirm(@PathVariable String orderNo) {
        return ApiResponse.ok("取货成功", orderService.confirmPickup(SecurityUtils.current(), orderNo));
    }

    @Operation(summary = "管理端订单列表")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin/page")
    public ApiResponse<Page<BizOrder>> adminPage(@RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "10") int size,
                                                 @RequestParam(required = false) String status,
                                                 @RequestParam(required = false) String keyword) {
        LoginUser user = SecurityUtils.current();
        return ApiResponse.ok(orderService.adminPage(page, size, status, keyword));
    }
}
