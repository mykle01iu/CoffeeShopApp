package com.coffeeshop.client.ui.home;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class HomePriceFormatTest {
    @Test
    public void formatsSingleAndMultiSizePrices() {
        assertEquals("55.000đ", HomeSections.formatPrice(55000));
        assertEquals("từ 55.000đ", HomeSections.formatPrice(55000, true));
        assertEquals("85.000đ", HomeSections.formatPrice(85000, false));
    }
}
