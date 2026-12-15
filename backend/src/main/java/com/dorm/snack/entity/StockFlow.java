package com.dorm.snack.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("stock_flow")
public class StockFlow {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long productId;
    private Long cabinetId;
    /** SALE / REPLENISH / ADJUST / RESTORE */
    private String type;
    private Integer changeQty;
    private Integer beforeStock;
    private Integer afterStock;
    private String orderNo;
    private String operator;
    private String remark;
    private LocalDateTime createdAt;
}
