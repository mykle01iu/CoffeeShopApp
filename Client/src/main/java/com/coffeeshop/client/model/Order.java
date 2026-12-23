package com.coffeeshop.client.model;

import java.util.Collections;
import java.util.List;

public final class Order {
    public final String id;
    public final List<CartItem> items;
    public final List<OrderItemView> itemViews;
    public final int subtotal;
    public final int extrasItemsSubtotal;
    public final int shippingFee;
    public final int discount;
    public final int total;
    public final boolean hasLocalTotals;
    public final String voucherCode;
    public final PaymentMethod paymentMethod;
    public final String address;
    public final String receiverName;
    public final String phone;
    public final String note;
    public final String createdAt;
    public final OrderStatus status;
    public final int pointsEarned;
    public final Integer rating;
    public final String reviewText;
    public final String reviewedAt;

    public Order(String id, List<CartItem> items, int subtotal, int shippingFee, int discount,
                 int total, String voucherCode, PaymentMethod paymentMethod, String address,
                 String note, String createdAt, OrderStatus status, int pointsEarned) {
        this.id = id;
        this.items = items != null ? Collections.unmodifiableList(items) : Collections.emptyList();
        this.itemViews = defaultViews(this.items);
        this.subtotal = subtotal;
        this.extrasItemsSubtotal = 0;
        this.shippingFee = shippingFee;
        this.discount = discount;
        this.total = total;
        this.hasLocalTotals = false;
        this.voucherCode = voucherCode;
        this.paymentMethod = paymentMethod;
        this.address = address;
        this.receiverName = "";
        this.phone = "";
        this.note = note;
        this.createdAt = createdAt;
        this.status = status;
        this.pointsEarned = pointsEarned;
        this.rating = null;
        this.reviewText = null;
        this.reviewedAt = null;
    }

    public Order(String id, List<CartItem> items, int subtotal, int shippingFee, int discount,
                 int total, String voucherCode, PaymentMethod paymentMethod, String receiverName,
                 String phone, String address, String note, String createdAt, OrderStatus status, int pointsEarned) {
        this(id, items, null, subtotal, shippingFee, discount, total, voucherCode, paymentMethod, receiverName, phone, address, note, createdAt, status, pointsEarned);
    }

    public Order(String id, List<CartItem> items, List<OrderItemView> itemViews, int subtotal, int shippingFee,
                 int discount, int total, String voucherCode, PaymentMethod paymentMethod, String receiverName,
                 String phone, String address, String note, String createdAt, OrderStatus status, int pointsEarned) {
        this(id, items, itemViews, subtotal, shippingFee, discount, total, voucherCode, paymentMethod,
                receiverName, phone, address, note, createdAt, status, pointsEarned, false);
    }

    public Order(String id, List<CartItem> items, List<OrderItemView> itemViews, int subtotal, int shippingFee,
                 int discount, int total, String voucherCode, PaymentMethod paymentMethod, String receiverName,
                 String phone, String address, String note, String createdAt, OrderStatus status, int pointsEarned,
                 boolean hasLocalTotals) {
        this(id, items, itemViews, subtotal, shippingFee, discount, total, voucherCode, paymentMethod,
                receiverName, phone, address, note, createdAt, status, pointsEarned, hasLocalTotals, 0);
    }

    public Order(String id, List<CartItem> items, List<OrderItemView> itemViews, int subtotal, int shippingFee,
                 int discount, int total, String voucherCode, PaymentMethod paymentMethod, String receiverName,
                 String phone, String address, String note, String createdAt, OrderStatus status, int pointsEarned,
                 boolean hasLocalTotals, int extrasItemsSubtotal) {
        this(id, items, itemViews, subtotal, shippingFee, discount, total, voucherCode, paymentMethod,
                receiverName, phone, address, note, createdAt, status, pointsEarned, hasLocalTotals,
                extrasItemsSubtotal, null, null, null);
    }

    public Order(String id, List<CartItem> items, List<OrderItemView> itemViews, int subtotal, int shippingFee,
                 int discount, int total, String voucherCode, PaymentMethod paymentMethod, String receiverName,
                 String phone, String address, String note, String createdAt, OrderStatus status, int pointsEarned,
                 boolean hasLocalTotals, int extrasItemsSubtotal, Integer rating, String reviewText, String reviewedAt) {
        this.id=id; this.items=items != null ? Collections.unmodifiableList(items) : Collections.emptyList();
        this.itemViews = itemViews != null ? Collections.unmodifiableList(itemViews) : defaultViews(this.items);
        this.subtotal=subtotal; this.shippingFee=shippingFee; this.discount=discount; this.total=total;
        this.extrasItemsSubtotal=extrasItemsSubtotal;
        this.hasLocalTotals=hasLocalTotals;
        this.voucherCode=voucherCode; this.paymentMethod=paymentMethod; this.receiverName=receiverName;
        this.phone=phone; this.address=address; this.note=note; this.createdAt=createdAt; this.status=status; this.pointsEarned=pointsEarned;
        this.rating = rating;
        this.reviewText = reviewText;
        this.reviewedAt = reviewedAt;
    }

    public Order withReview(int newRating, String newReviewText, String newReviewedAt) {
        return new Order(id, items, itemViews, subtotal, shippingFee, discount, total, voucherCode, paymentMethod,
                receiverName, phone, address, note, createdAt, status, pointsEarned, hasLocalTotals,
                extrasItemsSubtotal, newRating, newReviewText, newReviewedAt);
    }

    private static List<OrderItemView> defaultViews(List<CartItem> items) {
        java.util.ArrayList<OrderItemView> views = new java.util.ArrayList<>();
        for (CartItem item : items) views.add(new OrderItemView(item.product.name, item.quantity,
                item.getLineTotal(), item.getOptionSummary(), item.product.imageRes, item.product.id, item.options));
        return Collections.unmodifiableList(views);
    }
}
