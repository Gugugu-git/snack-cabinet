package com.dorm.snack.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("dorm_member")
public class DormMember {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long dormId;
    private Long userId;
    private BigDecimal shareRatio;
    private LocalDateTime joinedAt;
}
