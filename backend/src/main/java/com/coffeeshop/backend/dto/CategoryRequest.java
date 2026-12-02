package com.coffeeshop.backend.dto;

import com.coffeeshop.backend.entity.Category;
import com.coffeeshop.backend.validation.TextColumn;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank(message = "Mã danh mục không được để trống")
        @Size(max = 50, message = "Mã danh mục tối đa 50 ký tự")
        String code,

        @NotBlank(message = "Tên danh mục không được để trống")
        @Size(max = 255, message = "Tên danh mục tối đa 255 ký tự")
        String name,

        @TextColumn
        String description,

        Boolean available
) {
    public Category toEntity() {
        Category category = new Category();
        category.setCode(code);
        category.setName(name);
        category.setDescription(description);
        category.setAvailable(available);
        return category;
    }
}
