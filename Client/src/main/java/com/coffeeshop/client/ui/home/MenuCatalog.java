// Dữ liệu mẫu tĩnh – giữ trong code, sẽ chuyển sang backend sau.
package com.coffeeshop.client.ui.home;

import com.coffeeshop.client.R;

import com.coffeeshop.client.catalog.data.CatalogStore;
import com.coffeeshop.client.catalog.model.Product;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class MenuCatalog {
    private MenuCatalog() { }

    /**
     * Danh sách món cho Home/Menu. Khi đã tải được backend thì id = id trong database
     * (dạng chuỗi, ví dụ "2") và category = mã danh mục chữ thường (ví dụ "tea").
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
        return getFallbackProducts();
    }

    private static List<DrinkProduct> getFallbackProducts() {
        return Collections.unmodifiableList(Arrays.asList(
                // Cà phê phin / Ủ lạnh
                new DrinkProduct("thang", "Thắng", "Cà phê ủ lạnh, trái cây nhiệt đới.", "phin_cold", 65000, 4.9f, R.drawable.mm_thang),
                new DrinkProduct("truffle", "Truffle", "Kem nấm truffle, Arabica, Robusta.", "phin_cold", 50000, 4.9f, R.drawable.mm_truffle),
                new DrinkProduct("nau_truffle", "Nâu Truffle", "Nấm truffle, cà phê, sữa đặc.", "phin_cold", 45000, 4.8f, R.drawable.mm_nau_truffle),
                new DrinkProduct("nau", "Nâu", "Arabica Cầu Đất, Robusta Gia Lai, sữa đặc.", "phin_cold", 39000, 4.9f, R.drawable.mm_nau),
                new DrinkProduct("den", "Đen", "Arabica Cầu Đất, Robusta Gia Lai.", "phin_cold", 39000, 4.8f, R.drawable.mm_den),

                // Cà phê máy
                new DrinkProduct("cappu_latte", "Cappu / Latte", "Cappuccino / Latte thơm béo mịn màng.", "espresso", 55000, 4.9f, R.drawable.mm_cappu_latte),
                new DrinkProduct("ame_espresso", "Ame / Espresso", "Americano / Espresso đậm vị nguyên bản.", "espresso", 45000, 4.8f, R.drawable.mm_ame_espresso),
                new DrinkProduct("lan", "Lan", "Vani tự nhiên, cà phê, sữa.", "espresso", 60000, 4.9f, R.drawable.mm_lan),
                new DrinkProduct("da_lat", "Đà Lạt", "Cà phê, kem tươi.", "espresso", 45000, 4.8f, R.drawable.mm_da_lat),

                // Syphon
                new DrinkProduct("o_long_sua", "Ô long sữa", "Sữa, trà ô long.", "syphon", 55000, 4.9f, R.drawable.mm_o_long_sua),
                new DrinkProduct("o_long_nhai_sua", "Ô long nhài sữa", "Hoa nhài, sữa, trà ô long.", "syphon", 55000, 4.9f, R.drawable.mm_o_long_nhai_sua),
                new DrinkProduct("phong_lan", "Phong Lan", "Vani tự nhiên, sữa, trà ô long.", "syphon", 55000, 4.8f, R.drawable.mm_phong_lan),
                new DrinkProduct("phan_xi_pang", "Phan Xi Păng", "Cốt dừa đá xay, trà ô long.", "syphon", 55000, 4.8f, R.drawable.mm_phan_xi_pang),
                new DrinkProduct("phu_van", "Phù Vân", "Kem tươi, trà ô long.", "syphon", 45000, 4.7f, R.drawable.mm_phu_van),

                // Moka Pot
                new DrinkProduct("tam", "Tấm", "Gạo rang, sữa, trà ô long.", "moka_pot", 55000, 4.9f, R.drawable.mm_tam),
                new DrinkProduct("khoi_blao", "Khói B'Lao", "Khói, hoa ngọc lan, sữa trà ô long.", "moka_pot", 55000, 4.8f, R.drawable.mm_khoi_blao),

                // French Press
                new DrinkProduct("tra_vo_ca_phe", "Trà vỏ cà phê", "Chanh vàng, vỏ cà phê.", "french_press", 55000, 4.8f, R.drawable.mm_tra_vo_ca_phe),
                new DrinkProduct("o_long_dao_do", "Ô long đào đỏ", "Đào đỏ, trà ô long.", "french_press", 55000, 4.9f, R.drawable.mm_o_long_dao_do),
                new DrinkProduct("gam", "Gấm", "Hoa nhài, quả vải, trà ô long.", "french_press", 55000, 4.9f, R.drawable.mm_gam),

                // Ô long Matcha
                new DrinkProduct("san_may", "Săn Mây", "Ô long matcha, sữa dừa, kem matcha.", "matcha", 85000, 4.9f, R.drawable.mm_san_may),
                new DrinkProduct("matcha_coco_latte", "Matcha Coco Latte", "Sữa tươi, kem matcha latte.", "matcha", 60000, 4.8f, R.drawable.mm_matcha_coco_latte),

                // Cold Brew
                new DrinkProduct("si_mo", "Si Mơ", "Mơ má đào, thạch trà vỏ, trà ô long ủ lạnh.", "cold_brew", 65000, 4.9f, R.drawable.mm_si_mo),
                new DrinkProduct("lang_biang", "Lang Biang", "Mứt hoa nhài, trà ô long ủ lạnh.", "cold_brew", 55000, 4.8f, R.drawable.mm_lang_biang),
                new DrinkProduct("o_long_nhiet_doi", "Ô long nhiệt đới", "Trái cây nhiệt đới, trà ô long ủ lạnh.", "cold_brew", 55000, 4.9f, R.drawable.mm_o_long_nhiet_doi),
                new DrinkProduct("bong", "Bông", "Kem phô mai, vani, hoa nhài, ô long ủ lạnh.", "cold_brew", 65000, 4.8f, R.drawable.mm_bong)
        ));
    }
}
