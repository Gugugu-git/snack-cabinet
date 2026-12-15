package com.dorm.snack.dto;

import lombok.Data;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

@Data
public class StockChangeRequest {
    @NotNull
    @Min(value = 1, message = "数量必须大于 0")
    private Integer quantity;
    private String remark;
}
