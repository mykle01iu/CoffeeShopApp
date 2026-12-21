package com.coffeeshop.client.data;

import com.coffeeshop.client.model.Order;
import com.coffeeshop.client.model.OrderReview;

import java.util.List;

/** Kho dữ liệu đánh giá đơn hàng (chờ đánh giá, đã đánh giá, gửi đánh giá). */
public interface ReviewRepository {

    interface Callback {
        void onSuccess(OrderReview review);
        void onError(String message);
    }

    List<Order> getPendingReviews();

    List<OrderReview> getMyReviews();

    boolean hasReviewed(String orderId);

    void submitReview(String orderId, int rating, List<String> tags, String comment, Callback callback);
}
