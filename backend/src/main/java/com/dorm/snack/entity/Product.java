package com.dorm.snack.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("product")
public class Product {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long cabinetId;
    private String name;
    private String category;
    private java.math.BigDecimal price;
    private java.math.BigDecimal costPrice;
    private Integer stock;
    private Integer stockThreshold;
    private String imageUrl;
    private String description;
    /** 1 上架 0 下架 */
    private Integer status;
    private Integer salesCount;

    @com.baomidou.mybatisplus.annotation.Version
    private Integer version;

    @com.baomidou.mybatisplus.annotation.TableLogic
    private Integer deleted;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
