package com.dorm.snack.controller;

import com.dorm.snack.common.ApiResponse;
import com.dorm.snack.service.AiService;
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

@Tag(name = "11 AI 补货建议", description = "移动平均 + 线性回归的补货量测算")
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SHAREHOLDER')")
public class AiController {

    private final AiService aiService;

    @Operation(summary = "补货建议")
    @GetMapping("/replenish")
    public ApiResponse<List<Map<String, Object>>> replenish(
            @RequestParam(defaultValue = "14") int days,
            @RequestParam(defaultValue = "7") int leadDays) {
        return ApiResponse.ok(aiService.suggestions(days, leadDays));
    }
}
