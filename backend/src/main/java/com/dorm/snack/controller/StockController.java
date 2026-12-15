package com.dorm.snack.controller;

import com.dorm.snack.common.ApiResponse;
import com.dorm.snack.mapper.StockFlowMapper;
import com.dorm.snack.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "08 库存", description = "库存流水与低库存")
@RestController
@RequestMapping("/api/stock")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SHAREHOLDER')")
public class StockController {

    private final StockFlowMapper stockFlowMapper;
    private final ProductService productService;

    @Operation(summary = "最近库存流水")
    @GetMapping("/flows")
    public ApiResponse<List<Map<String, Object>>> flows(@RequestParam(defaultValue = "50") int limit) {
        return ApiResponse.ok(stockFlowMapper.recentWithProduct(Math.min(limit, 200)));
    }

    @Operation(summary = "低库存商品")
    @GetMapping("/low-stock")
    public ApiResponse<?> lowStock() {
        return ApiResponse.ok(productService.lowStock());
    }
}
