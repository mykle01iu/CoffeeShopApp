package com.coffeeshop.client.data.remote.dto;

import java.util.List;

/** DTO cho API GET /api/home. */
public final class HomeDtos {
    private HomeDtos() { }

    public static final class HomeResponseDto {
        public List<ProductDto> bestSellers;
        public List<ProductDto> newProducts;
        public List<ProductDto> topSellingProducts;
        public List<ProductDto> recommendations;
        public List<ProductDto> featuredProducts;
        public List<PostDto> events;
        public List<PostDto> news;
        public List<PostDto> promotions;
    }

    public static final class PostDto {
        public Long id;
        public String slug;
        public String title;
        public String summary;
        public String content;
        public String imageUrl;
        public String type;
        public String publishedAt;
    }
}
