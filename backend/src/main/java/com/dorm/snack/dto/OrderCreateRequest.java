package com.dorm.snack.dto;

import lombok.Data;

import javax.validation.Valid;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

@Data
public class OrderCreateRequest {
    @NotEmpty(message = "请选择商品")
    @Valid
    private List<Item> items;
    private String cabinetToken;
    private String remark;

    @Data
    public static class Item {
        @NotNull(message = "商品ID不能为空")
        private Long productId;
        @NotNull(message = "数量不能为空")
        @Min(value = 1, message = "数量至少为 1")
        private Integer quantity;
    }
}
