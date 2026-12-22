package com.coffeeshop.client.catalog.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.coffeeshop.client.R;
import com.coffeeshop.client.catalog.model.Product;
import com.coffeeshop.client.data.CartRepository;
import com.coffeeshop.client.data.remote.ApiClient;
import com.coffeeshop.client.data.remote.ApiErrors;
import com.coffeeshop.client.ui.common.NetworkUtils;
import com.coffeeshop.client.data.remote.dto.CategoryDto;
import com.coffeeshop.client.data.remote.dto.ProductDto;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Bộ nhớ đệm danh mục + sản phẩm lấy từ backend (GET /api/categories, GET /api/products).
 * Khi đã tải xong, ProductRepository / MenuCatalog / MockData đều đọc dữ liệu từ đây,
 * nên mọi màn hình (Home, Menu, danh sách, chi tiết, giỏ hàng) dùng cùng một nguồn.
 */
public final class CatalogStore {
    private static final String PREFS = "moc_mien_catalog";
    private static final String KEY_CART_RESET = "cart_reset_for_api_ids";

    public interface LoadCallback {
        void onLoaded();
        void onError(String message);
    }

    /** Danh mục từ backend: code (ví dụ "COFFEE") và tên hiển thị (ví dụ "Cà phê"). */
    public static final class CategoryItem {
        public final String code;
        public final String name;

        CategoryItem(String code, String name) {
            this.code = code;
            this.name = name;
        }

        /** Khóa dùng để lọc trên Home/Menu, ví dụ "coffee". */
        public String key() {
            return code.toLowerCase(Locale.ROOT);
        }
    }


    private static volatile boolean loaded;
    private static volatile List<Product> products = Collections.emptyList();
    private static volatile List<CategoryItem> categories = Collections.emptyList();
    private static volatile List<ProductDto.ToppingDto> serverToppings = Collections.emptyList();
    private static final Map<Integer, String> categoryCodeByProductId = new HashMap<>();
    private static final Map<Integer, ProductDto> dtoByProductId = new HashMap<>();
    private static boolean loading;
    private static final List<LoadCallback> pending = new ArrayList<>();

    private CatalogStore() { }

    public static boolean isLoaded() { return loaded; }
    public static List<Product> getProducts() { return products; }
    public static List<CategoryItem> getCategories() { return categories; }
    public static List<ProductDto.ToppingDto> getServerToppings() { return serverToppings; }

    public static synchronized ProductDto dtoOf(int productId) {
        return dtoByProductId.get(productId);
    }

    /** Mã danh mục (chữ thường) của sản phẩm, ví dụ "tea". */
    public static synchronized String categoryKeyOf(int productId) {
        String code = categoryCodeByProductId.get(productId);
        return code == null ? "" : code.toLowerCase(Locale.ROOT);
    }

    /** Tải danh mục rồi sản phẩm. Gọi nhiều lần cùng lúc thì chỉ có một request thật. */
    public static void load(Context context, LoadCallback callback) {
        Context app = context.getApplicationContext();
        if (!NetworkUtils.isOnline(app)) { if (callback != null) callback.onError(app.getString(R.string.offline_message)); return; }
        synchronized (CatalogStore.class) {
            if (callback != null) pending.add(callback);
            if (loading) return;
            loading = true;
        }
        ApiClient.get(app).getCategories().enqueue(new Callback<List<CategoryDto>>() {
            @Override
            public void onResponse(Call<List<CategoryDto>> call, Response<List<CategoryDto>> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    finish(false, ApiErrors.fromResponse(response, app.getString(R.string.catalog_category_error_fallback)));
                    return;
                }
                loadProducts(app, response.body());
            }

            @Override
            public void onFailure(Call<List<CategoryDto>> call, Throwable t) {
                if (call.isCanceled()) { finishCancelled(); return; }
                finish(false, ApiErrors.fromFailure(t));
            }
        });
    }

    private static void loadProducts(Context app, List<CategoryDto> categoryDtos) {
        ApiClient.get(app).getProducts().enqueue(new Callback<List<ProductDto>>() {
            @Override
            public void onResponse(Call<List<ProductDto>> call, Response<List<ProductDto>> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    finish(false, ApiErrors.fromResponse(response, app.getString(R.string.catalog_products_error_fallback)));
                    return;
                }
                apply(app, categoryDtos, response.body());
                finish(true, null);
            }

            @Override
            public void onFailure(Call<List<ProductDto>> call, Throwable t) {
                if (call.isCanceled()) { finishCancelled(); return; }
                finish(false, ApiErrors.fromFailure(t));
            }
        });
    }

    private static synchronized void apply(Context app, List<CategoryDto> categoryDtos, List<ProductDto> productDtos) {
        Map<String, String> nameByCode = new HashMap<>();
        List<CategoryItem> newCategories = new ArrayList<>();
        if (categoryDtos == null) categoryDtos = Collections.emptyList();
        if (productDtos == null) productDtos = Collections.emptyList();
        for (CategoryDto dto : categoryDtos) {
            if (dto == null || dto.code == null || dto.code.trim().isEmpty()) continue;
            // Backend dùng Boolean; chỉ đưa danh mục được bật rõ ràng vào menu.
            if (!Boolean.TRUE.equals(dto.available)) continue;
            String code = dto.code.trim().toUpperCase(Locale.ROOT);
            String name = dto.name == null || dto.name.trim().isEmpty() ? code : dto.name.trim();
            nameByCode.put(code, name);
            newCategories.add(new CategoryItem(code, name));
        }

        Map<String, Product> localByName = localProductsByName();
        List<Product> newProducts = new ArrayList<>();
        categoryCodeByProductId.clear();
        dtoByProductId.clear();
        for (ProductDto dto : productDtos) {
            if (dto == null || dto.id == null || dto.name == null) continue;
            // Chỉ hiển thị món đang được bật trong trang quản trị.
            if (!Boolean.TRUE.equals(dto.available)) continue;
            if (dto.id < 1 || dto.id > Integer.MAX_VALUE) continue;
            int id = dto.id.intValue();
            String code = dto.category == null ? "" : dto.category.trim().toUpperCase(Locale.ROOT);
            // Ẩn sản phẩm thuộc danh mục đã bị tắt hoặc không tồn tại.
            // Sản phẩm không có mã danh mục hợp lệ cũng không thể xếp vào menu.
            if (code.isEmpty() || !nameByCode.containsKey(code)) continue;
            String categoryName = nameByCode.containsKey(code) ? nameByCode.get(code) : code;
            int price = dto.price == null ? 0 : dto.price.intValue();

            // Backend chưa có ảnh/đánh giá: dùng ảnh có sẵn trong app nếu trùng tên, nếu không dùng logo.
            Product local = localByName.get(normalize(dto.name));
            int imageRes = local != null ? local.imageRes : R.drawable.logo_moc_mien_icon;
            float rating = 0f;
            int reviewCount = 0;
            String imageUrl = dto.imageUrl == null || dto.imageUrl.trim().isEmpty() ? null : dto.imageUrl.trim();

            newProducts.add(new Product(id, dto.name.trim(), categoryName, price, rating, reviewCount,
                    dto.description == null ? "" : dto.description.trim(), imageRes, imageUrl));
            categoryCodeByProductId.put(id, code);
            dtoByProductId.put(id, dto);
        }

        categories = Collections.unmodifiableList(newCategories);
        products = Collections.unmodifiableList(newProducts);
        loaded = true;
        resetCartOnceForApiIds(app);
    }

    private static void resetCartOnceForApiIds(Context app) {
        SharedPreferences preferences = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (preferences.getBoolean(KEY_CART_RESET, false)) return;
        CartRepository.clear(app);
        preferences.edit().putBoolean(KEY_CART_RESET, true).apply();
    }

    private static void finish(boolean success, String error) {
        List<LoadCallback> callbacks;
        synchronized (CatalogStore.class) {
            loading = false;
            callbacks = new ArrayList<>(pending);
            pending.clear();
        }
        for (LoadCallback callback : callbacks) {
            if (success) callback.onLoaded();
            else callback.onError(error);
        }
    }

    private static void finishCancelled() {
        synchronized (CatalogStore.class) { loading = false; pending.clear(); }
    }

    private static Map<String, Product> localProductsByName() {
        Map<String, Product> map = new HashMap<>();
        for (Product p : ProductRepository.getFallbackProducts()) map.put(normalize(p.name), p);
        return map;
    }

    private static String normalize(String value) {
        String text = value == null ? "" : value.toLowerCase(Locale.ROOT);
        return Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").replace('đ', 'd').replaceAll("\\s+", " ").trim();
    }
}
