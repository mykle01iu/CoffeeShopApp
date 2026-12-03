package com.coffeeshop.client.data.remote.dto;

import java.math.BigDecimal;
import java.util.List;

/** Phản hồi đơn hàng từ backend. */
public final class OrderResponseDto {
    public Long id;
    public Long userId;
    public String customerName;
    public String customerEmail;
    public String status;
    public BigDecimal totalAmount;
    public String createdAt;
    public List<Item> items;

    /** Sản phẩm trong phản hồi đơn hàng. */
    public static final class Item {
        public Long productId;
        public String productName;
        public BigDecimal unitPrice;
        public Integer quantity;
        public BigDecimal lineTotal;
    }
}
