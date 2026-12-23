package com.coffeeshop.client.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/** DTO phản hồi danh sách đánh giá theo sản phẩm (GET /api/products/{id}/reviews?page=0&size=20). */
public final class ProductReviewDtos {
    private ProductReviewDtos() { }

    public static final class ProductReviewsResponseDto {
        public Long productId;

        @SerializedName(value = "reviewCount", alternate = {"totalReviews", "totalCount", "totalElements"})
        public Integer reviewCount;

        @SerializedName(value = "averageRating", alternate = {"avgRating", "rating"})
        public Double averageRating;

        @SerializedName(value = "reviews", alternate = {"content", "items"})
        public List<ReviewItemDto> reviews;
    }

    public static final class ReviewItemDto {
        public Long id;
        public Long orderId;

        @SerializedName(value = "customerName", alternate = {"userName", "authorName", "author", "displayName"})
        public String customerName;

        public Integer rating;

        @SerializedName(value = "comment", alternate = {"reviewText", "content"})
        public String comment;

        @SerializedName(value = "reviewedAt", alternate = {"createdAt", "date"})
        public String reviewedAt;
    }
}
