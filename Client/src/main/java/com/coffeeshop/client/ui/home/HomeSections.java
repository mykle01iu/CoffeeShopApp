package com.coffeeshop.client.ui.home;

import com.coffeeshop.client.catalog.model.Product;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Cấu hình các nhóm món nổi bật trên Trang chủ & định dạng giá hiển thị. */
public final class HomeSections {
    // TODO: Thay bằng API bán chạy / gợi ý khi backend hỗ trợ.
    private static final List<String> BEST_SELLER_NAMES = Arrays.asList(
            "si mo", "tra vo ca phe", "nau"
    );
    private static final List<String> FOR_YOU_NAMES = Arrays.asList(
            "khoi b'lao", "lang biang", "nau truffle"
    );
    private static final String MUST_TRY_NAME = "san may";

    private static final Set<String> TWO_SIZE_DRINKS = new HashSet<>(Arrays.asList(
            "o long sua", "o long nhai sua", "phong lan", "tam", "khoi b'lao",
            "tra vo ca phe", "o long dao do", "gam", "lang biang", "o long nhiet doi"
    ));

    private HomeSections() { }

    public static List<Product> getBestSellers(List<Product> all) {
        return pickByNames(all, BEST_SELLER_NAMES, 3);
    }

    public static List<Product> getForYou(List<Product> all) {
        return pickByNames(all, FOR_YOU_NAMES, 3);
    }

    public static Product getMustTry(List<Product> all) {
        if (all == null || all.isEmpty()) return null;
        for (Product p : all) {
            if (HomeImages.normalize(p.name).equals(MUST_TRY_NAME)) return p;
        }
        return all.get(0);
    }

    public static boolean hasMultipleSizes(String productName) {
        return TWO_SIZE_DRINKS.contains(HomeImages.normalize(productName));
    }

    public static String formatPrice(int price) {
        return formatPrice(price, false);
    }

    public static String formatPrice(int price, boolean hasMultipleSizes) {
        NumberFormat nf = NumberFormat.getIntegerInstance(new Locale("vi", "VN"));
        String formatted = nf.format(price).replace(',', '.') + "đ";
        return hasMultipleSizes ? "từ " + formatted : formatted;
    }

    private static List<Product> pickByNames(List<Product> all, List<String> names, int fallbackLimit) {
        List<Product> picked = new ArrayList<>();
        if (all == null || all.isEmpty()) return picked;
        for (String target : names) {
            for (Product p : all) {
                if (HomeImages.normalize(p.name).equals(target) && !picked.contains(p)) {
                    picked.add(p);
                    break;
                }
            }
        }
        if (picked.isEmpty()) {
            for (int i = 0; i < Math.min(fallbackLimit, all.size()); i++) {
                picked.add(all.get(i));
            }
        }
        return picked;
    }
}
