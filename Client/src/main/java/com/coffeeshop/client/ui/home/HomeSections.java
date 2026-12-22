package com.coffeeshop.client.ui.home;

import com.coffeeshop.client.catalog.data.CatalogStore;
import com.coffeeshop.client.catalog.model.Product;
import com.coffeeshop.client.data.remote.dto.ProductDto;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Phân nhóm món nổi bật trên Trang chủ từ dữ liệu backend & định dạng giá hiển thị. */
public final class HomeSections {

    private HomeSections() { }

    public static List<Product> getBestSellers(List<Product> all) {
        return slice(all, 0, 3);
    }

    public static List<Product> getForYou(List<Product> all) {
        if (all == null || all.isEmpty()) return Collections.emptyList();
        if (all.size() <= 3) return slice(all, 0, 3);
        return slice(all, 3, 6);
    }

    public static Product getMustTry(List<Product> all) {
        if (all == null || all.isEmpty()) return null;
        return all.get(0);
    }

    public static boolean hasMultipleSizes(String productName) {
        if (productName == null) return false;
        String norm = HomeImages.normalize(productName);
        for (Product p : CatalogStore.getProducts()) {
            if (p != null && HomeImages.normalize(p.name).equals(norm)) {
                ProductDto dto = CatalogStore.dtoOf(p.id);
                return dto != null && dto.sizes != null && dto.sizes.size() > 1;
            }
        }
        return false;
    }

    public static String formatPrice(int price) {
        return formatPrice(price, false);
    }

    public static String formatPrice(int price, boolean hasMultipleSizes) {
        NumberFormat nf = NumberFormat.getIntegerInstance(new Locale("vi", "VN"));
        return nf.format(price).replace(',', '.') + "đ";
    }

    private static List<Product> slice(List<Product> all, int start, int endExclusive) {
        if (all == null || all.isEmpty() || start >= all.size()) return Collections.emptyList();
        int end = Math.min(endExclusive, all.size());
        return new ArrayList<>(all.subList(start, end));
    }
}
