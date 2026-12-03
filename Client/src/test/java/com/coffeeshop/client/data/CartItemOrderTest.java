package com.coffeeshop.client.data;

import com.coffeeshop.client.catalog.model.Product;
import com.coffeeshop.client.model.CartItem;
import com.coffeeshop.client.model.IceLevel;
import com.coffeeshop.client.model.SelectedOptions;
import com.coffeeshop.client.model.Size;
import com.coffeeshop.client.model.SugarLevel;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class CartItemOrderTest {
    @Test
    public void sortsByCatalogPositionThenLineKeyDeterministically() {
        Product firstInCatalog = product(90);
        Product secondInCatalog = product(10);
        CartItem laterProduct = new CartItem(secondInCatalog, 1);
        CartItem firstProductLarge = new CartItem(firstInCatalog, options(Size.L), 1);
        CartItem firstProductSmall = new CartItem(firstInCatalog, options(Size.S), 1);

        List<CartItem> sorted = CartItemOrder.sort(
                Arrays.asList(laterProduct, firstProductLarge, firstProductSmall),
                Arrays.asList(firstInCatalog, secondInCatalog));

        assertEquals(90, sorted.get(0).product.id);
        assertEquals(90, sorted.get(1).product.id);
        assertTrue(sorted.get(0).getLineKey().compareTo(sorted.get(1).getLineKey()) < 0);
        assertEquals(10, sorted.get(2).product.id);

        List<CartItem> repeated = CartItemOrder.sort(
                Arrays.asList(laterProduct, firstProductLarge, firstProductSmall),
                Arrays.asList(firstInCatalog, secondInCatalog));
        assertEquals(keys(sorted), keys(repeated));
    }

    private static List<String> keys(List<CartItem> items) {
        return Arrays.asList(items.get(0).getLineKey(), items.get(1).getLineKey(),
                items.get(2).getLineKey());
    }

    private static Product product(int id) {
        return new Product(id, "item " + id, "coffee", 100, 0, 0, "", 0);
    }

    private static SelectedOptions options(Size size) {
        return new SelectedOptions(size, SugarLevel.HUNDRED, IceLevel.NORMAL,
                Collections.emptyList(), false, "");
    }
}
