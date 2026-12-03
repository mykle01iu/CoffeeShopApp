package com.coffeeshop.client.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.coffeeshop.client.catalog.data.CatalogStore;
import com.coffeeshop.client.catalog.data.ProductRepository;
import com.coffeeshop.client.catalog.model.Product;
import com.coffeeshop.client.model.CartItem;
import com.coffeeshop.client.model.IceLevel;
import com.coffeeshop.client.model.SelectedOptions;
import com.coffeeshop.client.model.Size;
import com.coffeeshop.client.model.SugarLevel;
import com.coffeeshop.client.model.Topping;
import com.coffeeshop.client.model.OrderLine;
import com.coffeeshop.client.model.OrderLineMerger;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Lưu và đọc giỏ hàng cục bộ bằng SharedPreferences. */
public final class CartRepository {
    public static final int MAX_QTY_PER_PRODUCT = 100;
    public static final int MAX_DISTINCT_PRODUCTS = 50;
    private static final String PREF_NAME = "moc_mien_cart";
    private static final String LINE_PREFIX = "line_";
    private static final String META_PREFIX = "line_meta_";

    /** Kết quả khi thay đổi giỏ hàng. */
    public enum ChangeResult { OK, LIMIT_QUANTITY, LIMIT_PRODUCTS }

    private CartRepository() { }

    /** Thêm số lượng sản phẩm với tuỳ chọn đã chọn vào giỏ. */
    public static synchronized ChangeResult add(Context context, Product product, SelectedOptions options, int quantity) {
        if (context == null || product == null || quantity <= 0) return ChangeResult.OK;
        SharedPreferences preferences = preferences(context);
        SelectedOptions selected = options == null ? SelectedOptions.defaults() : options;
        int currentProductQuantity = quantityForProduct(preferences, product.id);
        if (currentProductQuantity + quantity > MAX_QTY_PER_PRODUCT) return ChangeResult.LIMIT_QUANTITY;
        if (currentProductQuantity == 0 && distinctProductCount(preferences) >= MAX_DISTINCT_PRODUCTS) return ChangeResult.LIMIT_PRODUCTS;
        String key = lineKey(product.id, selected);
        String metaKey = metaKey(product.id, selected);
        preferences.edit().putInt(key, preferences.getInt(key, 0) + quantity).putString(metaKey, serialize(selected)).apply();
        return ChangeResult.OK;
    }

    /** Thêm một sản phẩm với tuỳ chọn mặc định. */
    public static ChangeResult add(Context context, Product product) {
        return product == null ? ChangeResult.OK : add(context, product, OptionsConfig.forProduct(product).defaults(context), 1);
    }

    /** Cập nhật tuỳ chọn và số lượng của một dòng, gộp vào dòng trùng tuỳ chọn nếu có. */
    public static synchronized ChangeResult update(Context context, CartItem oldItem, SelectedOptions nextOptions, int quantity) {
        if (context == null || oldItem == null) return ChangeResult.OK;
        SharedPreferences preferences = preferences(context);
        SelectedOptions next = nextOptions == null ? SelectedOptions.defaults() : nextOptions;
        int currentProductQuantity = quantityForProduct(preferences, oldItem.product.id) - oldItem.quantity;
        if (quantity > 0 && currentProductQuantity + quantity > MAX_QTY_PER_PRODUCT) return ChangeResult.LIMIT_QUANTITY;
        String oldKey = lineKey(oldItem.product.id, oldItem.options);
        String oldMeta = metaKey(oldItem.product.id, oldItem.options);
        SharedPreferences.Editor editor = preferences.edit().remove(oldKey).remove(oldMeta);
        if (quantity > 0) {
            String newKey = lineKey(oldItem.product.id, next);
            String newMeta = metaKey(oldItem.product.id, next);
            int existingTarget = preferences.getInt(newKey, 0) - (newKey.equals(oldKey) ? oldItem.quantity : 0);
            int merged = existingTarget + quantity;
            if (merged > MAX_QTY_PER_PRODUCT) return ChangeResult.LIMIT_QUANTITY;
            editor.putInt(newKey, merged).putString(newMeta, serialize(next));
        }
        editor.apply();
        return ChangeResult.OK;
    }

    /** Trả các dòng giỏ, gắn sản phẩm và giá mới nhất từ catalog hiện tại. */
    public static synchronized List<CartItem> getItems(Context context) {
        if (context == null) return Collections.emptyList();
        SharedPreferences preferences = preferences(context);
        migrateNoteKeys(preferences);
        Map<Integer, Product> products = productsById();
        List<CartItem> items = new ArrayList<>();
        for (Map.Entry<String, ?> entry : preferences.getAll().entrySet()) {
            String key = entry.getKey();
            if (!key.startsWith(LINE_PREFIX) || !(entry.getValue() instanceof Integer)) continue;
            int quantity = (Integer) entry.getValue();
            if (quantity <= 0) continue;
            int separator = key.indexOf('_', LINE_PREFIX.length());
            if (separator < 0) continue;
            int productId;
            try { productId = Integer.parseInt(key.substring(LINE_PREFIX.length(), separator)); } catch (NumberFormatException exception) { continue; }
            Product product = products.get(productId);
            if (product == null) continue;
            String hash = key.substring(separator + 1);
            SelectedOptions options = deserialize(preferences.getString(META_PREFIX + productId + "_" + hash, null));
            if (options == null) options = OptionsConfig.forProduct(product).defaults(context);
            items.add(new CartItem(product, options, quantity));
        }
        return Collections.unmodifiableList(CartItemOrder.sort(items, ProductRepository.getProducts()));
    }

    /** Tăng số lượng một dòng và kiểm tra giới hạn gộp theo sản phẩm. */
    public static synchronized ChangeResult increase(Context context, CartItem item) {
        if (context == null || item == null) return ChangeResult.OK;
        SharedPreferences preferences = preferences(context);
        int currentQuantity = preferences.getInt(lineKey(item.product.id, item.options), 0);
        return currentQuantity <= 0 ? ChangeResult.OK : setQuantity(context, item, currentQuantity + 1);
    }

    /** Giảm số lượng một dòng; số lượng không dương sẽ xoá dòng. */
    public static synchronized ChangeResult decrease(Context context, CartItem item) {
        if (context == null || item == null) return ChangeResult.OK;
        SharedPreferences preferences = preferences(context);
        int currentQuantity = preferences.getInt(lineKey(item.product.id, item.options), 0);
        return currentQuantity <= 0 ? ChangeResult.OK : setQuantity(context, item, currentQuantity - 1);
    }

    /** Đặt số lượng một dòng trong giới hạn tổng của cùng sản phẩm. */
    public static synchronized ChangeResult setQuantity(Context context, CartItem item, int quantity) {
        if (context == null || item == null) return ChangeResult.OK;
        SharedPreferences preferences = preferences(context);
        String key = lineKey(item.product.id, item.options);
        int currentLineQuantity = preferences.getInt(key, 0);
        if (currentLineQuantity <= 0) return ChangeResult.OK;
        int otherQuantity = quantityForProduct(preferences, item.product.id) - currentLineQuantity;
        if (quantity > 0 && otherQuantity + quantity > MAX_QTY_PER_PRODUCT) return ChangeResult.LIMIT_QUANTITY;
        String meta = metaKey(item.product.id, item.options);
        SharedPreferences.Editor editor = preferences.edit();
        if (quantity <= 0) editor.remove(key).remove(meta);
        else editor.putInt(key, quantity);
        editor.apply();
        return ChangeResult.OK;
    }

    /** Xoá một dòng giỏ theo sản phẩm và tuỳ chọn. */
    public static synchronized void remove(Context context, CartItem item) {
        if (context == null || item == null) return;
        preferences(context).edit().remove(lineKey(item.product.id, item.options)).remove(metaKey(item.product.id, item.options)).apply();
    }

    /** Xoá toàn bộ dữ liệu giỏ hàng. */
    public static synchronized void clear(Context context) {
        if (context == null) return;
        SharedPreferences preferences = preferences(context);
        SharedPreferences.Editor editor = preferences.edit();
        for (String key : preferences.getAll().keySet()) if (key.startsWith(LINE_PREFIX) || key.startsWith(META_PREFIX)) editor.remove(key);
        editor.apply();
    }

    /** Tính tạm tính theo giá hiện tại và tuỳ chọn từng dòng. */
    public static int subtotal(Context context) {
        int total = 0;
        for (CartItem item : getItems(context)) total += item.getLineTotal();
        return total;
    }

    /** Tính tổng số ly hoặc món trong giỏ. */
    public static int totalQuantity(Context context) {
        int total = 0;
        for (CartItem item : getItems(context)) total += item.quantity;
        return total;
    }

    /** Xoá các dòng không còn trong catalog đã tải và trả số dòng đã xoá. */
    public static synchronized int pruneUnavailable(Context context) {
        if (context == null || !CatalogStore.isLoaded()) return 0;
        SharedPreferences preferences = preferences(context);
        Map<Integer, Product> products = productsById();
        SharedPreferences.Editor editor = preferences.edit();
        int removed = 0;
        for (String key : preferences.getAll().keySet()) {
            if (!key.startsWith(LINE_PREFIX)) continue;
            int separator = key.indexOf('_', LINE_PREFIX.length());
            if (separator < 0) continue;
            try {
                int productId = Integer.parseInt(key.substring(LINE_PREFIX.length(), separator));
                if (!products.containsKey(productId)) {
                    editor.remove(key).remove(META_PREFIX + key.substring(LINE_PREFIX.length()));
                    removed++;
                }
            } catch (NumberFormatException ignored) { }
        }
        if (removed > 0) editor.apply();
        return removed;
    }

    /** Tạo danh sách đặt hàng, gộp các dòng cùng productId và bỏ số lượng không hợp lệ. */
    public static List<OrderLine> toOrderItems(Context context) {
        return OrderLineMerger.merge(getItems(context));
    }

    private static SharedPreferences preferences(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    private static Map<Integer, Product> productsById() {
        Map<Integer, Product> products = new HashMap<>();
        for (Product product : ProductRepository.getProducts()) if (product != null) products.put(product.id, product);
        return products;
    }

    private static int quantityForProduct(SharedPreferences preferences, int productId) {
        int quantity = 0;
        String prefix = LINE_PREFIX + productId + "_";
        for (Map.Entry<String, ?> entry : preferences.getAll().entrySet()) if (entry.getKey().startsWith(prefix) && entry.getValue() instanceof Integer) quantity += (Integer) entry.getValue();
        return quantity;
    }

    private static void migrateNoteKeys(SharedPreferences preferences) {
        SharedPreferences.Editor editor = preferences.edit();
        boolean changed = false;
        Map<String, ?> entries = new HashMap<>(preferences.getAll());
        for (Map.Entry<String, ?> entry : entries.entrySet()) {
            String key = entry.getKey();
            if (!key.startsWith(LINE_PREFIX) || !(entry.getValue() instanceof Integer)) continue;
            int separator = key.indexOf('_', LINE_PREFIX.length());
            if (separator < 0) continue;
            int productId;
            try { productId = Integer.parseInt(key.substring(LINE_PREFIX.length(), separator)); } catch (NumberFormatException exception) { continue; }
            String oldHash = key.substring(separator + 1);
            SelectedOptions options = deserialize(preferences.getString(META_PREFIX + productId + "_" + oldHash, null));
            if (options == null || options.note.isEmpty() || oldHash.equals(String.valueOf(options.optionsHash()))) continue;
            String newKey = lineKey(productId, options);
            String newMeta = metaKey(productId, options);
            int quantity = (Integer) entry.getValue();
            editor.putInt(newKey, preferences.getInt(newKey, 0) + quantity).putString(newMeta, serialize(options));
            editor.remove(key).remove(META_PREFIX + productId + "_" + oldHash);
            changed = true;
        }
        if (changed) editor.apply();
    }

    private static int distinctProductCount(SharedPreferences preferences) {
        Map<String, Boolean> products = new HashMap<>();
        for (Map.Entry<String, ?> entry : preferences.getAll().entrySet()) {
            String key = entry.getKey();
            if (!key.startsWith(LINE_PREFIX) || !(entry.getValue() instanceof Integer) || (Integer) entry.getValue() <= 0) continue;
            int separator = key.indexOf('_', LINE_PREFIX.length());
            if (separator > 0) products.put(key.substring(LINE_PREFIX.length(), separator), Boolean.TRUE);
        }
        return products.size();
    }

    private static String lineKey(int productId, SelectedOptions options) { return LINE_PREFIX + productId + "_" + options.optionsHash(); }
    private static String metaKey(int productId, SelectedOptions options) { return META_PREFIX + productId + "_" + options.optionsHash(); }

    private static String serialize(SelectedOptions options) {
        try {
            JSONObject json = new JSONObject();
            json.put("size", options.size == null ? "" : options.size.name());
            json.put("sugar", options.sugar == null ? "" : options.sugar.name());
            json.put("ice", options.ice == null ? "" : options.ice.name());
            json.put("warm", options.warmUp);
            json.put("note", options.note);
            JSONArray toppings = new JSONArray();
            for (Topping topping : options.toppings) {
                JSONObject item = new JSONObject();
                item.put("id", topping.id);
                item.put("name", topping.name);
                item.put("price", topping.price);
                toppings.put(item);
            }
            json.put("toppings", toppings);
            return json.toString();
        } catch (Exception exception) { return ""; }
    }

    private static SelectedOptions deserialize(String raw) {
        if (raw == null) return null;
        try {
            JSONObject json = new JSONObject(raw);
            String size = json.optString("size");
            String sugar = json.optString("sugar");
            String ice = json.optString("ice");
            List<Topping> toppings = new ArrayList<>();
            JSONArray array = json.optJSONArray("toppings");
            if (array != null) for (int index = 0; index < array.length(); index++) {
                JSONObject topping = array.getJSONObject(index);
                toppings.add(new Topping(topping.getString("id"), topping.getString("name"), topping.getInt("price")));
            }
            return new SelectedOptions(size.isEmpty() ? null : Size.valueOf(size), sugar.isEmpty() ? null : SugarLevel.valueOf(sugar), ice.isEmpty() ? null : IceLevel.valueOf(ice), toppings, json.optBoolean("warm"), json.optString("note"));
        } catch (Exception exception) { return null; }
    }
}
