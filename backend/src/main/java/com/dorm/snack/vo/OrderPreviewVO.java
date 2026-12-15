package com.dorm.snack.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class OrderPreviewVO {
    private Long cabinetId;
    private String cabinetName;
    private List<Item> items;
    private BigDecimal totalAmount;
    private Integer itemCount;

    @Data
    public static class Item {
        private Long productId;
        private String name;
        private String imageUrl;
        private BigDecimal price;
        private Integer quantity;
        private BigDecimal amount;
        private Integer stock;
        private Boolean enough;
    }
}
