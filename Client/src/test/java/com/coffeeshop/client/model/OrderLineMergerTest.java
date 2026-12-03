package com.coffeeshop.client.model;

import static org.junit.Assert.assertEquals;

import com.coffeeshop.client.catalog.model.Product;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class OrderLineMergerTest {
    @Test
    public void mergesLinesWithSameProductId() {
        Product product = product(8);

        List<OrderLine> lines = OrderLineMerger.merge(Arrays.asList(
                new CartItem(product, 2),
                new CartItem(product, 4)));

        assertEquals(1, lines.size());
        assertEquals(8L, lines.get(0).productId);
        assertEquals(6, lines.get(0).quantity);
    }

    @Test
    public void skipsLinesWithNonPositiveQuantity() {
        Product product = product(8);

        List<OrderLine> lines = OrderLineMerger.merge(Arrays.asList(
                new CartItem(product, 3),
                new CartItem(product, 0),
                new CartItem(product, -2)));

        assertEquals(1, lines.size());
        assertEquals(3, lines.get(0).quantity);
    }

    @Test
    public void returnsEmptyListForEmptyInput() {
        assertEquals(Collections.emptyList(), OrderLineMerger.merge(Collections.emptyList()));
    }

    private Product product(int id) {
        return new Product(id, "Coffee", "coffee", 100, 0, 0, "", 0);
    }
}
