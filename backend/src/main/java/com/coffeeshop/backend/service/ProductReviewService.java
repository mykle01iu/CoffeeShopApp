package com.coffeeshop.backend.service;

import com.coffeeshop.backend.dto.ProductReviewResponse;
import com.coffeeshop.backend.repository.OrderRepository;
import com.coffeeshop.backend.repository.ProductRepository;
import com.coffeeshop.backend.util.TimestampMapper;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProductReviewService {
    private final ProductRepository products;
    private final OrderRepository orders;

    public ProductReviewService(ProductRepository products, OrderRepository orders) {
        this.products = products;
        this.orders = orders;
    }

    @Transactional(readOnly = true)
    public ProductReviewResponse reviews(Long productId, Integer page, Integer size) {
        if (!products.existsById(productId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found");
        long count = orders.countReviewsForProduct(productId);
        Double averageValue = orders.averageRatingForProduct(productId);
        double average = averageValue == null ? 0 : averageValue;
        int pageNumber = page == null ? 0 : Math.max(0, page);
        int pageSize = size == null ? 20 : Math.max(1, Math.min(100, size));
        var reviews = orders.findProductReviews(productId, PageRequest.of(pageNumber, pageSize))
                .map(r -> new ProductReviewResponse.Review(r.getOrderId(), r.getRating(), r.getComment(),
                        TimestampMapper.toOffsetDateTime(r.getReviewedAt()))).getContent();
        return new ProductReviewResponse(productId, count, average, reviews);
    }
}
