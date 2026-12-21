package com.coffeeshop.backend.dto;

import com.coffeeshop.backend.entity.Product;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductResponseTest {
    @Test
    void drinkOptionsFollowProductConfigurationInsteadOfCategoryCode() {
        Product product = Product.builder().id(1L).name("New category drink")
                .category("SPECIAL_DRINKS").price(BigDecimal.TEN).available(true)
                .isNew(true).isBestseller(false).supportsSugar(true).supportsIce(true)
                .supportsTemperature(false).build();

        ProductResponse response = ProductResponse.fromEntity(product, List.of(), List.of());

        assertTrue(response.isNew());
        assertEquals(List.of(0, 25, 50, 75, 100), response.customizationOptions().sugarPercentages());
        assertEquals(List.of("NONE", "LESS", "NORMAL"), response.customizationOptions().iceLevels());
        assertTrue(response.customizationOptions().temperatures().isEmpty());
    }
}
