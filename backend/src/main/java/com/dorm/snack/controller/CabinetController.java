package com.dorm.snack.controller;

import com.dorm.snack.common.ApiResponse;
import com.dorm.snack.entity.Cabinet;
import com.dorm.snack.service.CabinetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "04 柜机", description = "柜机管理与二维码 token")
@RestController
@RequestMapping("/api/cabinets")
@RequiredArgsConstructor
public class CabinetController {

    private final CabinetService cabinetService;

    @Value("${app.h5.base-url}")
    private String h5BaseUrl;

    @Operation(summary = "柜机列表")
    @GetMapping
    public ApiResponse<List<Cabinet>> list() {
        return ApiResponse.ok(cabinetService.listAll());
    }

    @Operation(summary = "柜机详情与扫码链接")
    @GetMapping("/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        Cabinet cabinet = cabinetService.getById(id);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("cabinet", cabinet);
        data.put("scanUrl", h5BaseUrl + "/s/" + cabinet.getQrToken());
        return ApiResponse.ok(data);
    }

    @Operation(summary = "新增柜机")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ApiResponse<Cabinet> create(@RequestBody Cabinet cabinet) {
        return ApiResponse.ok("柜机已创建", cabinetService.create(cabinet));
    }

    @Operation(summary = "编辑柜机")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping
    public ApiResponse<Cabinet> update(@RequestBody Cabinet cabinet) {
        return ApiResponse.ok("保存成功", cabinetService.update(cabinet));
    }

    @Operation(summary = "重置二维码 token")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{id}/reset-token")
    public ApiResponse<Cabinet> reset(@PathVariable Long id) {
        return ApiResponse.ok("二维码已重置", cabinetService.resetToken(id));
    }
}
