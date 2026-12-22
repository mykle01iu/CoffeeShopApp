package com.coffeeshop.client.catalog.data;

import com.coffeeshop.client.catalog.model.Product;
import java.util.Collections;
import java.util.List;

public final class ProductRepository {
    private ProductRepository() { }

    /** Sản phẩm lấy từ backend qua CatalogStore. */
    public static List<Product> getProducts() {
        if (CatalogStore.isLoaded()) return CatalogStore.getProducts();
        return Collections.emptyList();
    }
}
