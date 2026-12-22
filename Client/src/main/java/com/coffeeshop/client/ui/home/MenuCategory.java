package com.coffeeshop.client.ui.home;

import androidx.annotation.DrawableRes;

import com.coffeeshop.client.R;

import java.util.Locale;

/** 8 danh mục cố định cho màn Đặt hàng Mộc Miên. */
public enum MenuCategory {
    PHIN("Cà phê phin", "phin_cold", R.drawable.img_cat_phin),
    MAY("Cà phê máy", "espresso", R.drawable.img_cat_may),
    SYPHON("Syphon", "syphon", R.drawable.img_cat_syphon),
    MOKA("Moka pot", "moka_pot", R.drawable.img_cat_moka),
    FRENCH("French press", "french_press", R.drawable.img_cat_french),
    MATCHA("Ô long Matcha", "matcha", R.drawable.img_cat_matcha),
    COLD_BREW("Cold Brew", "cold_brew", R.drawable.img_cat_cold),
    TOPPING("Topping", "topping", 0);

    public final String displayName;
    public final String apiKey;
    @DrawableRes
    public final int headerImageRes;

    MenuCategory(String displayName, String apiKey, int headerImageRes) {
        this.displayName = displayName;
        this.apiKey = apiKey;
        this.headerImageRes = headerImageRes;
    }

    public static MenuCategory fromKey(String key) {
        if (key == null) return null;
        String lower = key.trim().toLowerCase(Locale.ROOT);
        for (MenuCategory c : values()) {
            if (c.apiKey.equals(lower)
                    || c.name().toLowerCase(Locale.ROOT).equals(lower)
                    || c.displayName.toLowerCase(Locale.ROOT).equals(lower)) {
                return c;
            }
        }
        if (lower.contains("phin") || lower.equals("coffee")) return PHIN;
        if (lower.contains("may") || lower.contains("máy") || lower.contains("machine") || lower.contains("espresso")) return MAY;
        if (lower.contains("syphon")) return SYPHON;
        if (lower.contains("moka")) return MOKA;
        if (lower.contains("french")) return FRENCH;
        if (lower.contains("matcha")) return MATCHA;
        if (lower.contains("cold")) return COLD_BREW;
        if (lower.contains("topping")) return TOPPING;
        return null;
    }
}
