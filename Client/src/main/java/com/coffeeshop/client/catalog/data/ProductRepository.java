// Dữ liệu mẫu tĩnh – giữ trong code, sẽ chuyển sang backend sau.
package com.coffeeshop.client.catalog.data;

import com.coffeeshop.client.R;
import com.coffeeshop.client.catalog.model.Product;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class ProductRepository {
    private ProductRepository() { }

    /** Sản phẩm từ backend nếu đã tải được, nếu chưa thì dùng danh sách mẫu bên dưới. */
    public static List<Product> getProducts() {
        if (CatalogStore.isLoaded()) return CatalogStore.getProducts();
        return getFallbackProducts();
    }

    /** Danh sách mẫu Mộc Miên: dùng khi chưa kết nối được backend và để lấy ảnh theo tên món. */
    public static List<Product> getFallbackProducts() {
        return Collections.unmodifiableList(Arrays.asList(
            // Cà phê phin / Ủ lạnh
            new Product(1, "Thắng", "Cà phê phin / Ủ lạnh", 65000, 4.9f, 38, "Cà phê ủ lạnh, trái cây nhiệt đới.", R.drawable.mm_thang),
            new Product(2, "Truffle", "Cà phê phin / Ủ lạnh", 50000, 4.9f, 32, "Kem nấm truffle, Arabica, Robusta.", R.drawable.mm_truffle),
            new Product(3, "Nâu Truffle", "Cà phê phin / Ủ lạnh", 45000, 4.8f, 29, "Nấm truffle, cà phê, sữa đặc.", R.drawable.mm_nau_truffle),
            new Product(4, "Nâu", "Cà phê phin / Ủ lạnh", 39000, 4.9f, 45, "Arabica Cầu Đất, Robusta Gia Lai, sữa đặc.", R.drawable.mm_nau),
            new Product(5, "Đen", "Cà phê phin / Ủ lạnh", 39000, 4.8f, 31, "Arabica Cầu Đất, Robusta Gia Lai.", R.drawable.mm_den),

            // Cà phê máy
            new Product(6, "Cappu / Latte", "Cà phê máy", 55000, 4.9f, 27, "Cappuccino / Latte thơm béo mịn màng.", R.drawable.mm_cappu_latte),
            new Product(7, "Ame / Espresso", "Cà phê máy", 45000, 4.8f, 24, "Americano / Espresso đậm vị nguyên bản.", R.drawable.mm_ame_espresso),
            new Product(8, "Lan", "Cà phê máy", 60000, 4.9f, 34, "Vani tự nhiên, cà phê, sữa.", R.drawable.mm_lan),
            new Product(9, "Đà Lạt", "Cà phê máy", 45000, 4.8f, 26, "Cà phê, kem tươi.", R.drawable.mm_da_lat),

            // Syphon
            new Product(10, "Ô long sữa", "Syphon", 55000, 4.9f, 52, "Sữa, trà ô long.", R.drawable.mm_o_long_sua),
            new Product(11, "Ô long nhài sữa", "Syphon", 55000, 4.9f, 48, "Hoa nhài, sữa, trà ô long.", R.drawable.mm_o_long_nhai_sua),
            new Product(12, "Phong Lan", "Syphon", 55000, 4.8f, 36, "Vani tự nhiên, sữa, trà ô long.", R.drawable.mm_phong_lan),
            new Product(13, "Phan Xi Păng", "Syphon", 55000, 4.8f, 30, "Cốt dừa đá xay, trà ô long.", R.drawable.mm_phan_xi_pang),
            new Product(14, "Phù Vân", "Syphon", 45000, 4.7f, 22, "Kem tươi, trà ô long.", R.drawable.mm_phu_van),

            // Moka Pot
            new Product(15, "Tấm", "Moka Pot", 55000, 4.9f, 41, "Gạo rang, sữa, trà ô long.", R.drawable.mm_tam),
            new Product(16, "Khói B'Lao", "Moka Pot", 55000, 4.8f, 33, "Khói, hoa ngọc lan, sữa trà ô long.", R.drawable.mm_khoi_blao),

            // French Press
            new Product(17, "Trà vỏ cà phê", "French Press", 55000, 4.8f, 25, "Chanh vàng, vỏ cà phê.", R.drawable.mm_tra_vo_ca_phe),
            new Product(18, "Ô long đào đỏ", "French Press", 55000, 4.9f, 44, "Đào đỏ, trà ô long.", R.drawable.mm_o_long_dao_do),
            new Product(19, "Gấm", "French Press", 55000, 4.9f, 39, "Hoa nhài, quả vải, trà ô long.", R.drawable.mm_gam),

            // Ô long Matcha
            new Product(20, "Săn Mây", "Ô long Matcha", 85000, 4.9f, 46, "Ô long matcha, sữa dừa, kem matcha.", R.drawable.mm_san_may),
            new Product(21, "Matcha Coco Latte", "Ô long Matcha", 60000, 4.8f, 35, "Sữa tươi, kem matcha latte.", R.drawable.mm_matcha_coco_latte),

            // Cold Brew
            new Product(22, "Si Mơ", "Cold Brew", 65000, 4.9f, 40, "Mơ má đào, thạch trà vỏ, trà ô long ủ lạnh.", R.drawable.mm_si_mo),
            new Product(23, "Lang Biang", "Cold Brew", 55000, 4.8f, 28, "Mứt hoa nhài, trà ô long ủ lạnh.", R.drawable.mm_lang_biang),
            new Product(24, "Ô long nhiệt đới", "Cold Brew", 55000, 4.9f, 37, "Trái cây nhiệt đới, trà ô long ủ lạnh.", R.drawable.mm_o_long_nhiet_doi),
            new Product(25, "Bông", "Cold Brew", 65000, 4.8f, 31, "Kem phô mai, vani, hoa nhài, ô long ủ lạnh.", R.drawable.mm_bong)
        ));
    }
}
