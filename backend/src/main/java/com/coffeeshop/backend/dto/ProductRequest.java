package com.coffeeshop.backend.dto;

import com.coffeeshop.backend.entity.Product;
import com.coffeeshop.backend.validation.TextColumn;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank(message = "Tên sản phẩm không được để trống")
        @Size(max = 255, message = "Tên sản phẩm tối đa 255 ký tự")
        String name,

        @TextColumn
        String description,

        @NotNull(message = "Giá sản phẩm không được để trống")
        @DecimalMin(value = "0.01", message = "Giá sản phẩm phải lớn hơn 0")
        @Digits(integer = 8, fraction = 2, message = "Giá sản phẩm tối đa 8 chữ số nguyên và 2 chữ số thập phân")
        BigDecimal price,

        @Size(max = 255, message = "URL ảnh tối đa 255 ký tự")
        String imageUrl,

        @NotBlank(message = "Danh mục không được để trống")
        @Size(max = 50, message = "Mã danh mục tối đa 50 ký tự")
        String category,

        Boolean available,
        Boolean isNew,
        Boolean isBestseller,
        Boolean supportsSugar,
        Boolean supportsIce,
        Boolean supportsTemperature
) {
    public ProductRequest(String name, String description, BigDecimal price,
                          String imageUrl, String category, Boolean available) {
        this(name, description, price, imageUrl, category, available,
                null, null, null, null, null);
    }

    public Product toEntity() {
        Product product = new Product();
        product.setName(name);
        product.setDescription(description);
        product.setPrice(price);
        product.setImageUrl(imageUrl);
        product.setCategory(category);
        product.setAvailable(available);
        product.setIsNew(isNew);
        product.setIsBestseller(isBestseller);
        product.setSupportsSugar(supportsSugar);
        product.setSupportsIce(supportsIce);
        product.setSupportsTemperature(supportsTemperature);
        return product;
    }
}
