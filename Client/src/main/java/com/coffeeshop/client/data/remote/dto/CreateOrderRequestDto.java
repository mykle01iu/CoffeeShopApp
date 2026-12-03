package com.coffeeshop.client.data.remote.dto;

import java.util.List;

/** Yêu cầu tạo đơn cho POST /api/orders. */
public final class CreateOrderRequestDto {
    public List<Item> items;

    public CreateOrderRequestDto(List<Item> items) {
        this.items = items;
    }

    /** Sản phẩm và số lượng trong yêu cầu tạo đơn. */
    public static final class Item {
        public Long productId;
        public Integer quantity;

        public Item(Long productId, Integer quantity) {
            this.productId = productId;
            this.quantity = quantity;
        }
    }
}
