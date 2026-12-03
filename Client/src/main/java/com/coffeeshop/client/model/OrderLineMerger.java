package com.coffeeshop.client.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Gộp các dòng giỏ thành dữ liệu đặt hàng theo productId. */
public final class OrderLineMerger {
    private OrderLineMerger() { }

    /** Gộp số lượng dương của các dòng cùng sản phẩm theo thứ tự xuất hiện. */
    public static List<OrderLine> merge(List<CartItem> items) {
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        if (items != null) {
            for (CartItem item : items) {
                if (item == null || item.product == null || item.quantity <= 0) continue;
                long productId = item.product.id;
                quantities.put(productId, quantities.getOrDefault(productId, 0) + item.quantity);
            }
        }
        List<OrderLine> lines = new ArrayList<>();
        for (Map.Entry<Long, Integer> entry : quantities.entrySet()) lines.add(new OrderLine(entry.getKey(), entry.getValue()));
        return Collections.unmodifiableList(lines);
    }
}
