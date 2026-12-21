package com.coffeeshop.backend.dto;

import com.coffeeshop.backend.entity.Product;
import com.coffeeshop.backend.entity.ProductSize;
import com.coffeeshop.backend.entity.Topping;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ProductResponse(
    Long id,
    String name,
    String description,
    BigDecimal price,
    String imageUrl,
    String category,
    Boolean available,
    Boolean isNew,
    Boolean isBestseller,
    LocalDateTime createdAt,
    List<ProductSizeDto> sizes,
    List<ToppingDto> toppings,
    CustomizationOptions customizationOptions
) {
    public static ProductResponse fromEntity(
            Product product,
            List<ProductSize> sizes,
            List<Topping> toppings) {
        return new ProductResponse(
            product.getId(),
            product.getName(),
            product.getDescription(),
            product.getPrice(),
            product.getImageUrl(),
            product.getCategory(),
            product.getAvailable(),
            product.getIsNew(),
            product.getIsBestseller(),
            product.getCreatedAt(),
            sizes != null ? sizes.stream()
                    .map(s -> new ProductSizeDto(s.getId(), s.getSize(), s.getPriceAddition()))
                    .toList() : List.of(),
            toppings != null ? toppings.stream()
                    .filter(Topping::getAvailable)
                    .map(t -> new ToppingDto(t.getId(), t.getName(), t.getPrice()))
                    .toList() : List.of(),
            new CustomizationOptions(
                    sizes != null && !sizes.isEmpty(),
                    toppings != null && !toppings.isEmpty(),
                    Boolean.TRUE.equals(product.getSupportsSugar()) ? List.of(0, 25, 50, 75, 100) : List.of(),
                    Boolean.TRUE.equals(product.getSupportsIce()) ? List.of("NONE", "LESS", "NORMAL") : List.of(),
                    Boolean.TRUE.equals(product.getSupportsTemperature()) ? List.of("HOT", "COLD") : List.of())
        );
    }

    public record ProductSizeDto(Long id, String size, BigDecimal priceAddition) {}
    public record ToppingDto(Long id, String name, BigDecimal price) {}
    public record CustomizationOptions(boolean supportsSize,
                                       boolean supportsToppings,
                                       List<Integer> sugarPercentages,
                                       List<String> iceLevels,
                                       List<String> temperatures) {}
}
