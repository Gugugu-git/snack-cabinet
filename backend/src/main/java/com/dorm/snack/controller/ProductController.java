package com.dorm.snack.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dorm.snack.common.ApiResponse;
import com.dorm.snack.dto.ProductRequest;
import com.dorm.snack.dto.StockChangeRequest;
import com.dorm.snack.entity.Product;
import com.dorm.snack.security.SecurityUtils;
import com.dorm.snack.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;

@Tag(name = "03 商品", description = "商品上架、下架、库存与补货")
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @Operation(summary = "柜机商品列表（含下架，管理端）")
    @GetMapping
    public ApiResponse<Page<Product>> page(@RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "10") int size,
                                           @RequestParam(required = false) Long cabinetId,
                                           @RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) Integer status) {
        return ApiResponse.ok(productService.page(page, size, cabinetId, keyword, status));
    }

    @Operation(summary = "低库存商品")
    @GetMapping("/low-stock")
    public ApiResponse<List<Product>> lowStock() {
        return ApiResponse.ok(productService.lowStock());
    }

    @Operation(summary = "新增商品")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ApiResponse<Product> create(@Valid @RequestBody ProductRequest req) {
        return ApiResponse.ok("上架成功", productService.create(req));
    }

    @Operation(summary = "编辑商品")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping
    public ApiResponse<Product> update(@Valid @RequestBody ProductRequest req) {
        return ApiResponse.ok("保存成功", productService.update(req));
    }

    @Operation(summary = "上架/下架")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}/status/{status}")
    public ApiResponse<Void> status(@PathVariable Long id, @PathVariable Integer status) {
        productService.changeStatus(id, status);
        return ApiResponse.ok(status == 1 ? "已上架" : "已下架", null);
    }

    @Operation(summary = "补货")
    @PreAuthorize("hasAnyRole('ADMIN','SHAREHOLDER')")
    @PostMapping("/{id}/replenish")
    public ApiResponse<Product> replenish(@PathVariable Long id, @Valid @RequestBody StockChangeRequest req) {
        return ApiResponse.ok("补货成功", productService.replenish(
                id, req.getQuantity(), SecurityUtils.current().getNickname() + " 补货", req.getRemark()));
    }

    @Operation(summary = "库存盘点调整")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/{id}/adjust/{target}")
    public ApiResponse<Product> adjust(@PathVariable Long id, @PathVariable Integer target,
                                       @RequestParam(required = false) String remark) {
        return ApiResponse.ok("调整成功", productService.adjust(
                id, target, SecurityUtils.current().getNickname(), remark));
    }
}
