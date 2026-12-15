package com.dorm.snack.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("pay_notify_log")
public class PayNotifyLog {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String notifyId;
    private String eventType;
    private String outTradeNo;
    private Integer verified;
    private String body;
    private LocalDateTime createdAt;
}
