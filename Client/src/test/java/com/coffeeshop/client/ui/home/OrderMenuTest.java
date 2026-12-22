package com.coffeeshop.client.ui.home;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class OrderMenuTest {
    @Test
    public void priceFormattingMatchesSpec() {
        assertEquals("55.000đ", OrderMenuCatalog.formatPrice(55000));
        assertEquals("55.000đ", OrderMenuCatalog.formatDrinkPriceLine(55000, 70000, null));
        assertEquals("45.000đ", OrderMenuCatalog.formatDrinkPriceLine(45000, 0, null));
        assertEquals("65.000đ", OrderMenuCatalog.formatDrinkPriceLine(65000, 0, "size L"));
        assertEquals("55.000đ", OrderMenuCatalog.formatDrinkPriceLine(55000, 0, "size M"));
    }

    @Test
    public void apiCategoryKeysMapToCategories() {
        assertEquals(MenuCategory.PHIN, OrderMenuCatalog.mapCategory("any", "PHIN"));
        assertEquals(MenuCategory.MAY, OrderMenuCatalog.mapCategory("any", "ESPRESSO"));
        assertEquals(MenuCategory.SYPHON, OrderMenuCatalog.mapCategory("any", "SYPHON"));
        assertEquals(MenuCategory.MOKA, OrderMenuCatalog.mapCategory("any", "MOKA_POT"));
        assertEquals(MenuCategory.FRENCH, OrderMenuCatalog.mapCategory("any", "FRENCH_PRESS"));
        assertEquals(MenuCategory.MATCHA, OrderMenuCatalog.mapCategory("any", "MATCHA"));
        assertEquals(MenuCategory.COLD_BREW, OrderMenuCatalog.mapCategory("any", "COLD_BREW"));
        assertEquals(MenuCategory.TOPPING, OrderMenuCatalog.mapCategory("any", "TOPPING"));
        assertNull(OrderMenuCatalog.mapCategory("any", null));
    }
}
