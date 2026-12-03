package com.coffeeshop.client.model;

/** Dòng đặt hàng tối thiểu dành cho payload của Ngày 7. */
public final class OrderLine {
    public final long productId;
    public final int quantity;

    public OrderLine(long productId, int quantity) {
        this.productId = productId;
        this.quantity = quantity;
    }
}
