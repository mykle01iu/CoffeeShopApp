package com.coffeeshop.client.data;

import android.content.Context;
import android.content.SharedPreferences;
import com.coffeeshop.client.model.CartItem;
import com.coffeeshop.client.model.OrderExtras;
import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class OrderExtrasStore {
    private static final String PREFS = "moc_mien_order_extras";
    private static final String INDEX = "index_";
    private static final Gson GSON = new Gson();
    private OrderExtrasStore() { }
    public static String key(String email, long id) { return "extras_" + (email == null ? "" : email) + "_" + id; }
    public static void save(Context context, String email, long id, OrderExtras extras) {
        SharedPreferences prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String key = key(email, id);
        List<Long> ids = readIndex(prefs, email);
        ids.remove(Long.valueOf(id)); ids.add(0, id);
        while (ids.size() > 100) prefs.edit().remove(key(email, ids.remove(ids.size() - 1))).apply();
        prefs.edit().putString(key, GSON.toJson(extras)).putString(INDEX + email, GSON.toJson(ids)).apply();
    }
    public static OrderExtras get(Context context, String email, long id) {
        String raw = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(key(email, id), null);
        if (raw == null) return null;
        try { return GSON.fromJson(raw, OrderExtras.class); } catch (RuntimeException e) { return null; }
    }
    public static OrderExtras fromCart(List<CartItem> items, String name, String phone, String address, String method, String note) {
        OrderExtras extras = new OrderExtras(); extras.receiverName=name; extras.phone=phone; extras.address=address; extras.paymentMethod=method; extras.note=note;
        if (items != null) for (CartItem item : items) {
            OrderExtras.Line line = new OrderExtras.Line(); line.productId=item.product.id; line.quantity=item.quantity;
            line.size=item.options.size == null ? null : item.options.size.name(); line.sugar=item.options.sugar == null ? null : item.options.sugar.name();
            line.ice=item.options.ice == null ? null : item.options.ice.name(); line.warmUp=item.options.warmUp; line.note=item.options.note;
            for (com.coffeeshop.client.model.Topping topping : item.options.toppings) line.toppingIds.add(topping.id);
            extras.lines.add(line);
        }
        return extras;
    }
    private static List<Long> readIndex(SharedPreferences prefs, String email) {
        try { java.lang.reflect.Type type = new com.google.gson.reflect.TypeToken<List<Long>>(){}.getType(); List<Long> result=GSON.fromJson(prefs.getString(INDEX+email,"[]"),type); return result==null?new ArrayList<>():result; }
        catch (RuntimeException e) { return new ArrayList<>(); }
    }
}
