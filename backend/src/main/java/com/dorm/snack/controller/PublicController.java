package com.dorm.snack.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dorm.snack.common.ApiResponse;
import com.dorm.snack.entity.Cabinet;
import com.dorm.snack.entity.Dorm;
import com.dorm.snack.entity.Product;
import com.dorm.snack.mapper.DormMapper;
import com.dorm.snack.service.CabinetService;
import com.dorm.snack.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "02 公共扫码入口", description = "无需登录：柜机二维码信息与在售商品")
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicController {

    private final CabinetService cabinetService;
    private final ProductService productService;
    private final DormMapper dormMapper;

    @Operation(summary = "扫码进入：根据二维码 token 获取柜机与在售商品")
    @GetMapping("/cabinet/{token}")
    public ApiResponse<Map<String, Object>> cabinet(@PathVariable String token) {
        Cabinet cabinet = cabinetService.getByToken(token);
        List<Product> products = productService.listByCabinet(cabinet.getId(), true);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("cabinet", cabinet);
        data.put("products", products);
        return ApiResponse.ok(data);
    }

    @Operation(summary = "宿舍列表（注册时选择）")
    @GetMapping("/dorms")
    public ApiResponse<List<Dorm>> dorms() {
        return ApiResponse.ok(dormMapper.selectList(new LambdaQueryWrapper<Dorm>()));
    }
}
