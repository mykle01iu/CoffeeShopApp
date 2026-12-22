package com.coffeeshop.client.ui.home;

import com.coffeeshop.client.catalog.data.CatalogStore;
import com.coffeeshop.client.catalog.model.Product;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class MenuCatalog {
    private MenuCatalog() { }

    /**
     * Danh sách món cho Home/Menu lấy từ backend qua CatalogStore.
     */
    public static List<DrinkProduct> getProducts() {
        if (CatalogStore.isLoaded()) {
            List<DrinkProduct> result = new ArrayList<>();
            for (Product p : CatalogStore.getProducts()) {
                result.add(new DrinkProduct(String.valueOf(p.id), p.name, p.description,
                        CatalogStore.categoryKeyOf(p.id), p.price, p.rating, p.imageRes));
            }
            return Collections.unmodifiableList(result);
        }
        return Collections.emptyList();
    }
}
