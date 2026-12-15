package com.dorm.snack.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("dividend_rule")
public class DividendRule {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long dormId;
    private String name;
    private BigDecimal platformFeeRate;
    private String periodType;
    private Integer status;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
