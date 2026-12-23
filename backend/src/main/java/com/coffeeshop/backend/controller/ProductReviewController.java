package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.dto.ProductReviewResponse;
import com.coffeeshop.backend.service.ProductReviewService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products/{productId}/reviews")
public class ProductReviewController {
    private final ProductReviewService reviews;

    public ProductReviewController(ProductReviewService reviews) { this.reviews = reviews; }

    @GetMapping
    public ProductReviewResponse reviews(@PathVariable Long productId,
                                         @RequestParam(required = false) Integer page,
                                         @RequestParam(required = false) Integer size) {
        return reviews.reviews(productId, page, size);
    }
}
