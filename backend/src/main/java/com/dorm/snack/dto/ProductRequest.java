package com.dorm.snack.dto;

import lombok.Data;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

@Data
public class ProductRequest {
    private Long id;
    @NotNull(message = "柜机不能为空")
    private Long cabinetId;
    @NotBlank(message = "商品名称不能为空")
    private String name;
    private String category;
    @NotNull(message = "售价不能为空")
    @DecimalMin(value = "0.01", message = "售价必须大于 0")
    private BigDecimal price;
    @NotNull(message = "成本价不能为空")
    @DecimalMin(value = "0.00", message = "成本价不能为负")
    private BigDecimal costPrice;
    @NotNull(message = "库存不能为空")
    @Min(value = 0, message = "库存不能为负")
    private Integer stock;
    private Integer stockThreshold;
    private String imageUrl;
    private String description;
    private Integer status;
}
