package com.dorm.snack.dto;

import lombok.Data;

import javax.validation.constraints.DecimalMax;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

@Data
public class DividendRuleRequest {
    @NotNull
    private Long dormId;
    @NotBlank
    private String name;
    @NotNull
    @DecimalMin("0.0000")
    @DecimalMax("0.5000")
    private BigDecimal platformFeeRate;
    private String remark;
}
