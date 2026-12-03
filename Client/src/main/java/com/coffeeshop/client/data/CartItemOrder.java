package com.coffeeshop.client.data;

import com.coffeeshop.client.catalog.model.Product;
import com.coffeeshop.client.model.CartItem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class CartItemOrder {
    private CartItemOrder() { }

    static List<CartItem> sort(List<CartItem> items, List<Product> products) {
        Map<Integer, Integer> positionByProductId = new HashMap<>();
        for (int index = 0; index < products.size(); index++) {
            Product product = products.get(index);
            if (product != null && !positionByProductId.containsKey(product.id)) {
                positionByProductId.put(product.id, index);
            }
        }

        List<CartItem> sorted = new ArrayList<>(items);
        sorted.sort((first, second) -> {
            int firstPosition = positionByProductId.getOrDefault(first.product.id, Integer.MAX_VALUE);
            int secondPosition = positionByProductId.getOrDefault(second.product.id, Integer.MAX_VALUE);
            int productOrder = Integer.compare(firstPosition, secondPosition);
            return productOrder != 0 ? productOrder : first.getLineKey().compareTo(second.getLineKey());
        });
        return sorted;
    }
}
