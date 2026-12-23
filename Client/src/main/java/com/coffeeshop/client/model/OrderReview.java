package com.coffeeshop.client.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Đánh giá của khách hàng cho một đơn hàng đã hoàn thành. */
public final class OrderReview {
    public final String orderId;
    public final int rating;
    public final List<String> tags;
    public final String comment;
    public final String createdAt;
    public final String orderSummary;
    public final int beansAwarded;

    public OrderReview(String orderId, int rating, List<String> tags,
                       String comment, String createdAt, String orderSummary) {
        this(orderId, rating, tags, comment, createdAt, orderSummary, 0);
    }

    public OrderReview(String orderId, int rating, List<String> tags,
                       String comment, String createdAt, String orderSummary, int beansAwarded) {
        this.orderId = orderId == null ? "" : orderId;
        this.rating = rating;
        this.tags = tags == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(tags));
        this.comment = comment == null ? "" : comment;
        this.createdAt = createdAt == null ? "" : createdAt;
        this.orderSummary = orderSummary == null ? "" : orderSummary;
        this.beansAwarded = Math.max(0, beansAwarded);
    }
}
