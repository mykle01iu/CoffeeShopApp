package com.coffeeshop.client.data.remote.dto;

import java.math.BigDecimal;
import java.util.List;

/** Phần tử của GET /api/products. Trường category là mã danh mục, ví dụ "COFFEE". */
public final class ProductDto {
    public Long id;
    public String name;
    public String description;
    public BigDecimal price;
    public String imageUrl;
    public String category;
    public Boolean available;
    public Boolean isNew;
    public Boolean isBestseller;
    public List<SizeDto> sizes;
    public List<ToppingDto> toppings;
    public CustomizationOptionsDto customizationOptions;

    public static final class SizeDto {
        public Long id;
        public String size;
        public BigDecimal priceAddition;
    }

    public static final class ToppingDto {
        public Long id;
        public String name;
        public BigDecimal price;
    }

    public static final class CustomizationOptionsDto {
        public Boolean supportsSize;
        public Boolean supportsToppings;
        public List<Integer> sugarPercentages;
        public List<String> iceLevels;
        public List<String> temperatures;
    }
}
