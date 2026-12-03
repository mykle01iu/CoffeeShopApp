package com.coffeeshop.client.data.remote.dto;

import java.math.BigDecimal;

/** Phần tử của GET /api/products. Trường category là mã danh mục, ví dụ "COFFEE". */
public final class ProductDto {
    public Long id;
    public String name;
    public String description;
    public BigDecimal price;
    public String imageUrl;
    public String category;
    public Boolean available;
}
