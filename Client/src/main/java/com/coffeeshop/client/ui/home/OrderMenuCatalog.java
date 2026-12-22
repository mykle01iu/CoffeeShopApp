package com.coffeeshop.client.ui.home;

import android.content.Context;
import android.util.Log;

import com.coffeeshop.client.R;
import com.coffeeshop.client.catalog.model.Product;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Ánh xạ 25 món + 4 topping Mộc Miên sang 8 MenuCategory và định dạng giá S4. */
public final class OrderMenuCatalog {
    private static final String TAG = "OrderMenuCatalog";

    public static final class Meta {
        public final MenuCategory category;
        public final String englishName;
        public final String ingredients;
        public final int priceM;
        public final int priceL;
        public final String singleSizeLabel;
        public final int imageRes;

        public Meta(MenuCategory category, String englishName, String ingredients,
                    int priceM, int priceL, String singleSizeLabel, int imageRes) {
            this.category = category;
            this.englishName = englishName;
            this.ingredients = ingredients;
            this.priceM = priceM;
            this.priceL = priceL;
            this.singleSizeLabel = singleSizeLabel;
            this.imageRes = imageRes;
        }
    }

    public static final class OrderEntry {
        public final MenuCategory category;
        public final String categoryKey;
        public final String categoryName;
        public final Product product; // null for static topping display if not in API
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

    // TODO: Thay bằng trường englishName / priceL / topping API khi backend hỗ trợ.
    private static final Map<String, Meta> META_BY_NAME = new LinkedHashMap<>();

    static {
        // 1. Cà phê phin
        put("Thắng", MenuCategory.PHIN, "Tropical Cold Brew", "Cà phê ủ lạnh, trái cây nhiệt đới", 65000, 0, null, R.drawable.mm_thang);
        put("Truffle", MenuCategory.PHIN, "Truffle Coffee", "Kem nấm truffle, Arabica, Robusta", 50000, 0, null, R.drawable.mm_truffle);
        put("Nâu Truffle", MenuCategory.PHIN, "Truffle Brown Coffee", "Nấm truffle, cà phê, sữa đặc", 45000, 0, null, R.drawable.mm_nau_truffle);
        put("Nâu", MenuCategory.PHIN, "Vietnamese Milk Coffee", "Arabica Cầu Đất, Robusta Gia Lai, sữa đặc", 39000, 0, null, R.drawable.mm_nau);
        put("Đen", MenuCategory.PHIN, "Black Coffee", "Arabica Cầu Đất, Robusta Gia Lai", 39000, 0, null, R.drawable.mm_den);

        // 2. Cà phê máy
        put("Cappu / Latte", MenuCategory.MAY, "Cappuccino / Latte", "Cà phê espresso, sữa tươi đánh bọt", 55000, 0, null, R.drawable.mm_cappu_latte);
        put("Ame / Espresso", MenuCategory.MAY, "Americano / Espresso", "Cà phê espresso nguyên bản", 45000, 0, null, R.drawable.mm_ame_espresso);
        put("Lan", MenuCategory.MAY, "Vanilla Latte", "Vani tự nhiên, cà phê, sữa", 60000, 0, null, R.drawable.mm_lan);
        put("Đà Lạt", MenuCategory.MAY, "Da Lat", "Cà phê, kem tươi", 45000, 0, null, R.drawable.mm_da_lat);

        // 3. Syphon
        put("Ô long sữa", MenuCategory.SYPHON, "Milk Oolong", "Sữa, trà ô long", 55000, 70000, null, R.drawable.mm_o_long_sua);
        put("Ô long nhài sữa", MenuCategory.SYPHON, "Jasmine Milk Oolong", "Hoa nhài, sữa, trà ô long", 55000, 70000, null, R.drawable.mm_o_long_nhai_sua);
        put("Phong Lan", MenuCategory.SYPHON, "Vanilla Milk Oolong", "Vani tự nhiên, sữa, trà ô long", 55000, 70000, null, R.drawable.mm_phong_lan);
        put("Phan Xi Păng", MenuCategory.SYPHON, "Fansipan", "Cốt dừa đá xay, trà ô long", 55000, 0, "size M", R.drawable.mm_phan_xi_pang);
        put("Phù Vân", MenuCategory.SYPHON, "Phu Van", "Kem tươi, trà ô long", 45000, 0, "size M", R.drawable.mm_phu_van);

        // 4. Moka pot
        put("Tấm", MenuCategory.MOKA, "Roasted Rice Milk Oolong", "Gạo rang, sữa, trà ô long", 55000, 70000, null, R.drawable.mm_tam);
        put("Khói B'Lao", MenuCategory.MOKA, "B'Lao Smoke", "Khói, hoa ngọc lan, sữa, trà ô long", 55000, 70000, null, R.drawable.mm_khoi_blao);

        // 5. French press
        put("Trà vỏ cà phê", MenuCategory.FRENCH, "Cascara Tea", "Chanh vàng, vỏ cà phê", 55000, 70000, null, R.drawable.mm_tra_vo_ca_phe);
        put("Ô long đào đỏ", MenuCategory.FRENCH, "Red Peach Oolong", "Đào đỏ, trà ô long", 55000, 70000, null, R.drawable.mm_o_long_dao_do);
        put("Gấm", MenuCategory.FRENCH, "Lychee Oolong", "Hoa nhài, quả vải, trà ô long", 55000, 70000, null, R.drawable.mm_gam);

        // 6. Ô long Matcha
        put("Săn Mây", MenuCategory.MATCHA, "Matcha Coco Ice Blended", "Ô long matcha, sữa dừa, kem matcha", 85000, 0, null, R.drawable.mm_san_may);
        put("Matcha Coco Latte", MenuCategory.MATCHA, "Matcha Coco Latte", "Sữa tươi, kem matcha latte", 60000, 0, null, R.drawable.mm_matcha_coco_latte);

        // 7. Cold Brew
        put("Si Mơ", MenuCategory.COLD_BREW, "Apricot Cold Brew Oolong", "Mơ má đào, thạch trà vỏ, trà ô long ủ lạnh", 65000, 0, "size L", R.drawable.mm_si_mo);
        put("Lang Biang", MenuCategory.COLD_BREW, "Lang Biang", "Mứt hoa nhài, trà ô long ủ lạnh", 55000, 70000, null, R.drawable.mm_lang_biang);
        put("Ô long nhiệt đới", MenuCategory.COLD_BREW, "Tropical Oolong", "Trái cây nhiệt đới, trà ô long ủ lạnh", 55000, 70000, null, R.drawable.mm_o_long_nhiet_doi);
        put("Bông", MenuCategory.COLD_BREW, "Jasmine Cold Brew Oolong", "Kem phô mai, vani, hoa nhài, ô long ủ lạnh", 65000, 0, "size L", R.drawable.mm_bong);

        // 8. Topping
        put("Thạch trà vỏ", MenuCategory.TOPPING, "Cascara Tea Jelly", "", 15000, 0, null, R.drawable.img_topping_1);
        put("Trân châu ô long", MenuCategory.TOPPING, "Oolong Boba", "", 10000, 0, null, R.drawable.img_topping_2);
        put("Trân châu gạo rang", MenuCategory.TOPPING, "Roasted Rice Boba", "", 10000, 0, null, R.drawable.img_topping_3);
        put("Trân châu phong lan", MenuCategory.TOPPING, "Vanilla Pearl", "", 10000, 0, null, R.drawable.img_topping_4);
    }

    private static final List<Product> STANDALONE_TOPPINGS = Arrays.asList(
            new Product(-101, "Thạch trà vỏ", "Topping", 15000, 5.0f, 0, "", R.drawable.img_topping_1),
            new Product(-102, "Trân châu ô long", "Topping", 10000, 5.0f, 0, "", R.drawable.img_topping_2),
            new Product(-103, "Trân châu gạo rang", "Topping", 10000, 5.0f, 0, "", R.drawable.img_topping_3),
            new Product(-104, "Trân châu phong lan", "Topping", 10000, 5.0f, 0, "", R.drawable.img_topping_4)
    );

    public static List<Product> getStandaloneToppingProducts() {
        return STANDALONE_TOPPINGS;
    }

    public static Product standaloneToppingProduct(OrderEntry entry) {
        if (entry == null) return null;
        if (entry.product != null) return entry.product;
        String norm = HomeImages.normalize(entry.name);
        for (Product p : STANDALONE_TOPPINGS) {
            if (HomeImages.normalize(p.name).equals(norm)) return p;
        }
        return new Product(-100 - Math.abs(norm.hashCode() % 900),
                entry.name, "Topping", entry.priceM, 5.0f, 0, "", entry.imageRes);
    }

    private OrderMenuCatalog() { }

    private static void put(String name, MenuCategory cat, String en, String ing,
                            int m, int l, String singleSize, int imageRes) {
        META_BY_NAME.put(HomeImages.normalize(name),
                new Meta(cat, en, ing, m, l, singleSize, imageRes));
    }

    public static MenuCategory mapCategory(String name, String apiCategory) {
        Meta meta = META_BY_NAME.get(HomeImages.normalize(name));
        if (meta != null) return meta.category;
        MenuCategory byApi = MenuCategory.fromKey(apiCategory);
        if (byApi != null) return byApi;
        try {
            Log.w(TAG, "Unknown product category mapping for: " + name + " (" + apiCategory + ")");
        } catch (Throwable ignored) { }
        return null;
    }

    public static Meta getMeta(String name) {
        return META_BY_NAME.get(HomeImages.normalize(name));
    }

    public static List<OrderEntry> buildGroupedEntries(Context context, List<Product> products) {
        if (com.coffeeshop.client.catalog.data.CatalogStore.isLoaded()) {
            List<OrderEntry> result = new ArrayList<>();
            if (products == null) return Collections.emptyList();
            for (Product p : products) {
                String catKey = com.coffeeshop.client.catalog.data.CatalogStore.categoryKeyOf(p.id);
                if (catKey.isEmpty() && p.category != null) {
                    catKey = p.category.trim().toLowerCase(Locale.ROOT);
                }
                String catName = p.category != null && !p.category.trim().isEmpty() ? p.category.trim() : catKey;
                MenuCategory enumCat = MenuCategory.fromKey(catKey);
                if (enumCat == null) enumCat = MenuCategory.fromKey(catName);
                boolean isTopping = enumCat == MenuCategory.TOPPING || "topping".equalsIgnoreCase(catKey);
                com.coffeeshop.client.data.remote.dto.ProductDto dto =
                        com.coffeeshop.client.catalog.data.CatalogStore.dtoOf(p.id);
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
