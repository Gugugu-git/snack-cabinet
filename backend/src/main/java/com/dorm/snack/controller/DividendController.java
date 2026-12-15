package com.dorm.snack.controller;

import com.dorm.snack.common.ApiResponse;
import com.dorm.snack.dto.DividendRuleRequest;
import com.dorm.snack.dto.SettlementRequest;
import com.dorm.snack.entity.DividendRule;
import com.dorm.snack.entity.Settlement;
import com.dorm.snack.security.SecurityUtils;
import com.dorm.snack.service.DividendService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;

@Tag(name = "10 分红结算", description = "分红规则、周期结算单与明细")
@RestController
@RequestMapping("/api/dividend")
@RequiredArgsConstructor
public class DividendController {

    private final DividendService dividendService;

    @Operation(summary = "结算单列表")
    @GetMapping("/settlements")
    @PreAuthorize("hasAnyRole('ADMIN','SHAREHOLDER')")
    public ApiResponse<List<Map<String, Object>>> settlements() {
        return ApiResponse.ok(dividendService.list());
    }

    @Operation(summary = "生成结算单")
    @PostMapping("/settlements")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Settlement> generate(@Valid @RequestBody SettlementRequest req) {
        return ApiResponse.ok("结算单已生成", dividendService.generate(
                req.getDormId(), req.getPeriod(), SecurityUtils.current().getNickname()));
    }

    @Operation(summary = "结算单详情")
    @GetMapping("/settlements/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','SHAREHOLDER')")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        return ApiResponse.ok(dividendService.detail(id));
    }

    @Operation(summary = "确认结算单")
    @PostMapping("/settlements/{id}/confirm")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<Settlement> confirm(@PathVariable Long id) {
        return ApiResponse.ok("结算单已确认", dividendService.confirm(id, SecurityUtils.current().getNickname()));
    }

    @Operation(summary = "分红规则")
    @GetMapping("/rule")
    @PreAuthorize("hasAnyRole('ADMIN','SHAREHOLDER')")
    public ApiResponse<DividendRule> rule(@RequestParam Long dormId) {
        return ApiResponse.ok(dividendService.ruleOf(dormId));
    }

    @Operation(summary = "保存分红规则")
    @PostMapping("/rule")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<DividendRule> saveRule(@Valid @RequestBody DividendRuleRequest req) {
        return ApiResponse.ok("规则已保存", dividendService.saveRule(req));
    }

    @Operation(summary = "宿舍成员与持股比例")
    @GetMapping("/members")
    @PreAuthorize("hasAnyRole('ADMIN','SHAREHOLDER')")
    public ApiResponse<List<Map<String, Object>>> members(@RequestParam Long dormId) {
        return ApiResponse.ok(dividendService.members(dormId));
    }

    @Operation(summary = "我的分红明细")
    @GetMapping("/my")
    public ApiResponse<List<Map<String, Object>>> my() {
        return ApiResponse.ok(dividendService.myDividends(SecurityUtils.currentUserId()));
    }
}
