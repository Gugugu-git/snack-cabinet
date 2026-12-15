package com.dorm.snack.controller;

import com.dorm.snack.common.ApiResponse;
import com.dorm.snack.service.StatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "07 销售统计", description = "经营看板、销售趋势、Top 商品")
@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SHAREHOLDER')")
public class StatsController {

    private final StatsService statsService;

    @Operation(summary = "看板汇总（今日/本月、趋势、Top 商品、状态分布）")
    @GetMapping("/dashboard")
    public ApiResponse<Map<String, Object>> dashboard() {
        return ApiResponse.ok(statsService.dashboard());
    }

    @Operation(summary = "日销售趋势")
    @GetMapping("/trend")
    public ApiResponse<List<Map<String, Object>>> trend(@RequestParam(defaultValue = "14") int days) {
        return ApiResponse.ok(statsService.trend(days));
    }

    @Operation(summary = "Top 商品")
    @GetMapping("/top")
    public ApiResponse<List<Map<String, Object>>> top(@RequestParam(defaultValue = "7") int days,
                                                      @RequestParam(defaultValue = "5") int limit) {
        return ApiResponse.ok(statsService.topProducts(days, limit));
    }

    @Operation(summary = "月度销售")
    @GetMapping("/monthly")
    public ApiResponse<List<Map<String, Object>>> monthly(@RequestParam(defaultValue = "6") int months) {
        return ApiResponse.ok(statsService.monthly(months));
    }

    @Operation(summary = "实时概览（WebSocket 断线时的兜底轮询）")
    @GetMapping("/realtime")
    public ApiResponse<Map<String, Object>> realtime() {
        return ApiResponse.ok(statsService.realtime());
    }
}
