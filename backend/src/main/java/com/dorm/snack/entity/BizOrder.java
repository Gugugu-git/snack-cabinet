package com.dorm.snack.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("biz_order")
public class BizOrder {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private Long userId;
    private Long cabinetId;
    private Long dormId;
    private BigDecimal totalAmount;
    private Integer itemCount;
    /** PENDING_PAYMENT / PAID / STOCK_FAILED / CANCELLED / COMPLETED / CLOSED */
    private String status;
    private String pickupCode;
    private LocalDateTime expireAt;
    private LocalDateTime payTime;
    private LocalDateTime finishTime;
    private String remark;
    private Integer version;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
