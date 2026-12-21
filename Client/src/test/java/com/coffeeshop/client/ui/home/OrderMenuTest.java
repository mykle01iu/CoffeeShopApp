package com.coffeeshop.client.ui.home;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

public class OrderMenuTest {
    @Test
    public void priceFormattingMatchesSpec() {
        assertEquals("55.000đ", OrderMenuCatalog.formatPrice(55000));
        assertEquals("M 55.000đ   L 70.000đ", OrderMenuCatalog.formatDrinkPriceLine(55000, 70000, null));
        assertEquals("45.000đ", OrderMenuCatalog.formatDrinkPriceLine(45000, 0, null));
        assertEquals("65.000đ  size L", OrderMenuCatalog.formatDrinkPriceLine(65000, 0, "size L"));
        assertEquals("55.000đ  size M", OrderMenuCatalog.formatDrinkPriceLine(55000, 0, "size M"));
    }

    @Test
    public void all25DrinksAnd4ToppingsMapToCategories() {
        String[] phin = {"Thắng", "Truffle", "Nâu Truffle", "Nâu", "Đen"};
        for (String s : phin) assertEquals(MenuCategory.PHIN, OrderMenuCatalog.mapCategory(s, null));

        String[] may = {"Cappu / Latte", "Ame / Espresso", "Lan", "Đà Lạt"};
        for (String s : may) assertEquals(MenuCategory.MAY, OrderMenuCatalog.mapCategory(s, null));

        String[] syphon = {"Ô long sữa", "Ô long nhài sữa", "Phong Lan", "Phan Xi Păng", "Phù Vân"};
        for (String s : syphon) assertEquals(MenuCategory.SYPHON, OrderMenuCatalog.mapCategory(s, null));

        String[] moka = {"Tấm", "Khói B'Lao"};
        for (String s : moka) assertEquals(MenuCategory.MOKA, OrderMenuCatalog.mapCategory(s, null));

        String[] french = {"Trà vỏ cà phê", "Ô long đào đỏ", "Gấm"};
        for (String s : french) assertEquals(MenuCategory.FRENCH, OrderMenuCatalog.mapCategory(s, null));

        String[] matcha = {"Săn Mây", "Matcha Coco Latte"};
        for (String s : matcha) assertEquals(MenuCategory.MATCHA, OrderMenuCatalog.mapCategory(s, null));

        String[] cold = {"Si Mơ", "Lang Biang", "Ô long nhiệt đới", "Bông"};
        for (String s : cold) assertEquals(MenuCategory.COLD_BREW, OrderMenuCatalog.mapCategory(s, null));

        String[] toppings = {"Thạch trà vỏ", "Trân châu ô long", "Trân châu gạo rang", "Trân châu phong lan"};
        for (String s : toppings) {
            assertEquals(MenuCategory.TOPPING, OrderMenuCatalog.mapCategory(s, null));
            assertNotNull(OrderMenuCatalog.getMeta(s));
        }
    }
}
