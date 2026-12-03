// Dữ liệu mẫu tĩnh – giữ trong code, sẽ chuyển sang backend sau.
package com.coffeeshop.client.data;

import com.coffeeshop.client.R;
import com.coffeeshop.client.catalog.data.CatalogStore;
import com.coffeeshop.client.model.Category;
import com.coffeeshop.client.model.Product;
import com.coffeeshop.client.ui.home.DrinkProduct;
import com.coffeeshop.client.ui.home.MenuCatalog;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Dữ liệu cho Home: lấy từ backend khi đã tải được, nếu chưa thì dùng menu mẫu. */
public final class MockData {
    private MockData() { }

    public static List<Category> getCategories() {
        if (CatalogStore.isLoaded()) {
            List<Category> result = new ArrayList<>();
            result.add(new Category("all", "Tất cả", R.drawable.ic_menu));
            for (CatalogStore.CategoryItem item : CatalogStore.getCategories()) {
                result.add(new Category(item.key(), item.name, iconFor(item.code)));
            }
            return Collections.unmodifiableList(result);
        }
        return Collections.unmodifiableList(Arrays.asList(
                new Category("all", "Tất cả", R.drawable.ic_menu),
                new Category("coffee", "Cà phê", R.drawable.ic_splash_cup),
                new Category("tea", "Trà", R.drawable.ic_splash_cup),
                new Category("smoothie", "Sinh tố", R.drawable.img_mango_smoothie),
                new Category("snack", "Bánh", R.drawable.img_snack_croissant)
        ));
    }

    private static int iconFor(String code) {
        switch (code) {
            case "COFFEE":
            case "TEA":
                return R.drawable.ic_splash_cup;
            case "SMOOTHIE":
            case "JUICE":
                return R.drawable.img_mango_smoothie;
            case "SNACK":
            case "CAKE":
                return R.drawable.img_snack_croissant;
            default:
                return R.drawable.ic_nav_cup;
        }
    }

    public static List<Product> getProducts() {
        List<Product> result = new ArrayList<>();
        for (DrinkProduct item : MenuCatalog.getProducts()) {
            result.add(new Product(item.id, item.category, item.name, item.description,
                    (double) item.priceVnd, item.rating, item.imageRes));
        }
        return Collections.unmodifiableList(result);
    }
}
