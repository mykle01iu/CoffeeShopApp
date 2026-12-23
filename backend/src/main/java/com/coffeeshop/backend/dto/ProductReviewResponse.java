package com.coffeeshop.backend.dto;

import java.time.OffsetDateTime;
import java.util.List;

public record ProductReviewResponse(Long productId, long reviewCount, double averageRating,
                                    List<Review> reviews) {
    public record Review(Long orderId, Integer rating, String comment, OffsetDateTime reviewedAt) { }
}
