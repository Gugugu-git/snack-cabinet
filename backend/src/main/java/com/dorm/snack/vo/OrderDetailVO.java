package com.dorm.snack.vo;

import com.dorm.snack.entity.BizOrder;
import com.dorm.snack.entity.OrderItem;
import com.dorm.snack.entity.Payment;
import lombok.Data;

import java.util.List;

@Data
public class OrderDetailVO {
    private BizOrder order;
    private List<OrderItem> items;
    private Payment payment;
    private String cabinetName;
}
