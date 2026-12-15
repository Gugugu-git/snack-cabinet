package com.dorm.snack.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;

@Data
public class SettlementRequest {
    @NotNull
    private Long dormId;
    /** yyyy-MM，缺省为上一个自然月 */
    private String period;
}
