package com.coffeeshop.client.model;

import static org.junit.Assert.assertEquals;

import com.coffeeshop.client.catalog.model.Product;
import java.util.Collections;
import org.junit.Test;

public final class CartItemPricingTest {
    @Test
    public void lineTotalIsBasePriceTimesQuantity() {
        CartItem item = new CartItem(product(), new SelectedOptions(
                Size.M, SugarLevel.HUNDRED, IceLevel.NORMAL,
                Collections.emptyList(), false, ""), 3);

        assertEquals(87000, item.getLineTotal());
    }

    @Test
    public void lineTotalIncludesSizeAndToppingSurcharges() {
        // Size M is default (+0), size L adds +10,000 VND, pearls add +7,000 VND.
        CartItem item = new CartItem(product(), new SelectedOptions(
                Size.L, SugarLevel.HUNDRED, IceLevel.NORMAL,
                Collections.singletonList(new Topping("pearls", "Trân châu", 7000)),
                false, ""), 2);

        assertEquals(92000, item.getLineTotal());
    }

    private static Product product() {
        return new Product(1, "Nâu đá", "Cà phê", 29000, 0, 0, "", 0);
    }
}
