package com.dorm.snack.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("notification")
public class Notification {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String roleTarget;
    /** LOW_STOCK / ORDER / PAYMENT / SYSTEM */
    private String type;
    private String title;
    private String content;
    private String refType;
    private Long refId;
    private Integer readFlag;
    private LocalDateTime createdAt;
}
