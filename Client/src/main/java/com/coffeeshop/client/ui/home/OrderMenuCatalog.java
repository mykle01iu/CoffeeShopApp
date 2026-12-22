package com.coffeeshop.client.ui.home;

import android.content.Context;

import com.coffeeshop.client.catalog.data.CatalogStore;
import com.coffeeshop.client.catalog.model.Product;
import com.coffeeshop.client.data.remote.dto.ProductDto;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Ánh xạ sản phẩm từ backend sang OrderEntry và định dạng giá S4. */
public final class OrderMenuCatalog {

    public static final class OrderEntry {
        public final MenuCategory category;
        public final String categoryKey;
        public final String categoryName;
        public final Product product;
        public final String name;
        public final String englishName;
        public final String ingredients;
        public final int priceM;
        public final int priceL;
        public final String singleSizeLabel;
        public final int imageRes;
        public final String imageUrl;
        public final boolean isTopping;

        public OrderEntry(MenuCategory category, String categoryKey, String categoryName,
                          Product product, String name, String englishName,
                          String ingredients, int priceM, int priceL, String singleSizeLabel,
                          int imageRes, String imageUrl, boolean isTopping) {
            this.category = category;
            this.categoryKey = categoryKey == null ? "" : categoryKey;
            this.categoryName = categoryName == null ? "" : categoryName;
            this.product = product;
            this.name = name;
            this.englishName = englishName;
            this.ingredients = ingredients;
            this.priceM = priceM;
            this.priceL = priceL;
            this.singleSizeLabel = singleSizeLabel;
            this.imageRes = imageRes;
            this.imageUrl = imageUrl;
            this.isTopping = isTopping;
        }

        public OrderEntry(MenuCategory category, Product product, String name, String englishName,
                          String ingredients, int priceM, int priceL, String singleSizeLabel,
                          int imageRes, String imageUrl, boolean isTopping) {
            this(category,
                    category != null ? category.apiKey : "",
                    category != null ? category.displayName : "",
                    product, name, englishName, ingredients, priceM, priceL, singleSizeLabel,
                    imageRes, imageUrl, isTopping);
        }

        public OrderEntry(MenuCategory category, Product product, String name, String englishName,
                          String ingredients, int priceM, int priceL, String singleSizeLabel,
                          int imageRes, boolean isTopping) {
            this(category, product, name, englishName, ingredients, priceM, priceL, singleSizeLabel, imageRes, null, isTopping);
        }
    }

    private OrderMenuCatalog() { }

    public static MenuCategory mapCategory(String name, String apiCategory) {
        return MenuCategory.fromKey(apiCategory);
    }

    public static List<OrderEntry> buildGroupedEntries(Context context, List<Product> products) {
        if (CatalogStore.isLoaded()) {
            List<OrderEntry> result = new ArrayList<>();
            if (products == null) return Collections.emptyList();
            for (Product p : products) {
                String catKey = CatalogStore.categoryKeyOf(p.id);
                if (catKey.isEmpty() && p.category != null) {
                    catKey = p.category.trim().toLowerCase(Locale.ROOT);
                }
                String catName = p.category != null && !p.category.trim().isEmpty() ? p.category.trim() : catKey;
                MenuCategory enumCat = MenuCategory.fromKey(catKey);
                if (enumCat == null) enumCat = MenuCategory.fromKey(catName);
                boolean isTopping = enumCat == MenuCategory.TOPPING || "topping".equalsIgnoreCase(catKey);
                ProductDto dto = CatalogStore.dtoOf(p.id);
                String desc = p.description != null ? p.description.trim() : "";
                String url = dto != null ? dto.imageUrl : p.imageUrl;
                result.add(new OrderEntry(
                        enumCat, catKey, catName, p, p.name, "", desc, p.price, 0, null, 0, url, isTopping));
            }
            return Collections.unmodifiableList(result);
        }
        return Collections.emptyList();
    }

    public static String formatPrice(int price) {
        NumberFormat nf = NumberFormat.getIntegerInstance(new Locale("vi", "VN"));
        return nf.format(price).replace(',', '.') + "đ";
    }

    public static String formatDrinkPriceLine(int priceM, int priceL, String singleSizeLabel) {
        return formatPrice(priceM);
    }
}
