package com.coffeeshop.client.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;

import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.model.AppNotification;
import com.coffeeshop.client.model.NotificationType;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Lưu thông báo mẫu và thông báo cục bộ trong SharedPreferences.
 * TODO(backend): Thay bằng GET /api/me/notifications, /unread-count, PATCH .../{id}/read khi backend hỗ trợ.
 */
public class DemoNotificationRepository implements NotificationRepository {

    public static final int PAGE_SIZE = 15;
    private static final String PREF_NAME = "mm_notifications";
    private static final String KEY_ITEMS = "items_json";
    private static final String KEY_SEEDED = "seeded_v1";

    private final Context appContext;
    private final SharedPreferences prefs;

    public DemoNotificationRepository(Context context) {
        this.appContext = context.getApplicationContext();
        String email = SessionManager.getEmail(appContext);
        String suffix = (email == null || email.trim().isEmpty())
                ? "guest"
                : email.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_");
        this.prefs = appContext.getSharedPreferences(PREF_NAME + "_" + suffix, Context.MODE_PRIVATE);
        ensureSeeded();
    }

    @Override
    public List<AppNotification> getNotifications(int page, @Nullable NotificationType type) {
        List<AppNotification> all = loadAll();
        List<AppNotification> filtered = new ArrayList<>();
        for (AppNotification n : all) {
            if (type == null || n.type == type) {
                filtered.add(n);
            }
        }
        int start = Math.max(0, page * PAGE_SIZE);
        if (start >= filtered.size()) return Collections.emptyList();
        int end = Math.min(filtered.size(), start + PAGE_SIZE);
        return new ArrayList<>(filtered.subList(start, end));
    }

    @Override
    public int getUnreadCount() {
        int count = 0;
        for (AppNotification n : loadAll()) {
            if (!n.read) count++;
        }
        return count;
    }

    @Override
    public void markRead(String id) {
        if (id == null || id.isEmpty()) return;
        List<AppNotification> list = loadAll();
        boolean changed = false;
        for (int i = 0; i < list.size(); i++) {
            AppNotification n = list.get(i);
            if (id.equals(n.id) && !n.read) {
                list.set(i, n.withRead(true));
                changed = true;
            }
        }
        if (changed) saveAll(list);
        try {
            long remoteId = Long.parseLong(id);
            if (remoteId > 0 && SessionManager.isLoggedIn(appContext)
                    && com.coffeeshop.client.ui.common.NetworkUtils.isOnline(appContext)) {
                com.coffeeshop.client.data.remote.ApiClient.get(appContext)
                        .markNotificationRead(remoteId)
                        .enqueue(new retrofit2.Callback<Void>() {
                            @Override public void onResponse(retrofit2.Call<Void> c, retrofit2.Response<Void> r) { }
                            @Override public void onFailure(retrofit2.Call<Void> c, Throwable t) { }
                        });
            }
        } catch (NumberFormatException ignored) { }
    }

    @Override
    public void markAllRead() {
        List<AppNotification> list = loadAll();
        boolean changed = false;
        for (int i = 0; i < list.size(); i++) {
            AppNotification n = list.get(i);
            if (!n.read) {
                list.set(i, n.withRead(true));
                changed = true;
            }
        }
        if (changed) saveAll(list);
        if (SessionManager.isLoggedIn(appContext)
                && com.coffeeshop.client.ui.common.NetworkUtils.isOnline(appContext)) {
            com.coffeeshop.client.data.remote.ApiClient.get(appContext)
                    .markAllNotificationsRead()
                    .enqueue(new retrofit2.Callback<Void>() {
                        @Override public void onResponse(retrofit2.Call<Void> c, retrofit2.Response<Void> r) { }
                        @Override public void onFailure(retrofit2.Call<Void> c, Throwable t) { }
                    });
        }
    }

    public void syncFromServer(Runnable onSynced) {
        if (!SessionManager.isLoggedIn(appContext)
                || !com.coffeeshop.client.ui.common.NetworkUtils.isOnline(appContext)) return;
        com.coffeeshop.client.data.remote.ApiClient.get(appContext)
                .getMyNotifications(0, 20)
                .enqueue(new retrofit2.Callback<com.coffeeshop.client.data.remote.dto.NotificationDtos.SpringPageDto<com.coffeeshop.client.data.remote.dto.NotificationDtos.NotificationItemDto>>() {
                    @Override
                    public void onResponse(
                            retrofit2.Call<com.coffeeshop.client.data.remote.dto.NotificationDtos.SpringPageDto<com.coffeeshop.client.data.remote.dto.NotificationDtos.NotificationItemDto>> call,
                            retrofit2.Response<com.coffeeshop.client.data.remote.dto.NotificationDtos.SpringPageDto<com.coffeeshop.client.data.remote.dto.NotificationDtos.NotificationItemDto>> response) {
                        if (!response.isSuccessful() || response.body() == null || response.body().content == null) return;
                        List<AppNotification> remote = new ArrayList<>();
                        for (com.coffeeshop.client.data.remote.dto.NotificationDtos.NotificationItemDto dto : response.body().content) {
                            if (dto == null || dto.id == null) continue;
                            NotificationType t;
                            try {
                                t = dto.type == null ? NotificationType.NEWS
                                        : NotificationType.valueOf(dto.type.trim().toUpperCase(Locale.ROOT));
                            } catch (IllegalArgumentException e) {
                                t = NotificationType.NEWS;
                            }
                            remote.add(new AppNotification(
                                    String.valueOf(dto.id),
                                    t,
                                    dto.title,
                                    dto.body,
                                    dto.link,
                                    System.currentTimeMillis(),
                                    Boolean.TRUE.equals(dto.read)));
                        }
                        if (!remote.isEmpty()) {
                            saveAll(remote);
                            if (onSynced != null) onSynced.run();
                        }
                    }

                    @Override
                    public void onFailure(
                            retrofit2.Call<com.coffeeshop.client.data.remote.dto.NotificationDtos.SpringPageDto<com.coffeeshop.client.data.remote.dto.NotificationDtos.NotificationItemDto>> call,
                            Throwable t) { }
                });
    }

    @Override
    public void addLocalNotification(NotificationType type, String title, String body, String link) {
        List<AppNotification> list = loadAll();
        String id = "local_" + System.currentTimeMillis() + "_" + list.size();
        list.add(0, new AppNotification(id, type, title, body, link, System.currentTimeMillis(), false));
        saveAll(list);
    }

    private void ensureSeeded() {
        if (prefs.getBoolean(KEY_SEEDED, false)) return;
        long now = System.currentTimeMillis();
        long hour = 60L * 60L * 1000L;
        long day = 24L * hour;

        List<AppNotification> seed = new ArrayList<>();
        seed.add(new AppNotification(
                "seed_1", NotificationType.ORDER,
                "Đơn #000040 đang giao",
                "Tài xế sẽ tới trong khoảng 15 phút.",
                "order/40", now - 30 * 60 * 1000L, false));
        seed.add(new AppNotification(
                "seed_2", NotificationType.PROMO,
                "Bạn nhận được voucher 10.000đ",
                "Dùng trước 20/01/2027 cho mọi thức uống tại Mộc Miên.",
                "deals", now - 2 * hour, false));
        seed.add(new AppNotification(
                "seed_3", NotificationType.TIER,
                "Chúc mừng bạn lên hạng Chồi Non!",
                "Quà lên hạng đã vào ví ưu đãi.",
                "tiers", now - day - hour, false));
        seed.add(new AppNotification(
                "seed_4", NotificationType.NEWS,
                "Mùa Giáng Sinh tại Mộc Miên",
                "Thử ngay món Si Mơ và Gấm ấm áp cho ngày se lạnh.",
                "home", now - 2 * day, true));
        seed.add(new AppNotification(
                "seed_5", NotificationType.PROMO,
                "Freeship đơn từ 99.000đ",
                "Nhập mã FREESHIP khi đặt giao tận nơi.",
                "deals", now - 4 * day, true));
        seed.add(new AppNotification(
                "seed_6", NotificationType.ORDER,
                "Đơn #000038 đã hoàn thành",
                "Cảm ơn bạn đã thưởng thức cùng Mộc Miên.",
                "order/38", now - 6 * day, true));

        saveAll(seed);
        prefs.edit().putBoolean(KEY_SEEDED, true).apply();
    }

    private List<AppNotification> loadAll() {
        String raw = prefs.getString(KEY_ITEMS, "[]");
        List<AppNotification> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                NotificationType type;
                try {
                    type = NotificationType.valueOf(o.optString("type", "NEWS"));
                } catch (IllegalArgumentException e) {
                    type = NotificationType.NEWS;
                }
                list.add(new AppNotification(
                        o.optString("id", ""),
                        type,
                        o.optString("title", ""),
                        o.optString("body", ""),
                        o.optString("link", "home"),
                        o.optLong("createdAt", System.currentTimeMillis()),
                        o.optBoolean("read", false)
                ));
            }
        } catch (JSONException ignored) {
        }
        return list;
    }

    private void saveAll(List<AppNotification> list) {
        JSONArray arr = new JSONArray();
        for (AppNotification n : list) {
            JSONObject o = new JSONObject();
            try {
                o.put("id", n.id);
                o.put("type", n.type.name());
                o.put("title", n.title);
                o.put("body", n.body);
                o.put("link", n.link);
                o.put("createdAt", n.createdAt);
                o.put("read", n.read);
                arr.put(o);
            } catch (JSONException ignored) {
            }
        }
        prefs.edit().putString(KEY_ITEMS, arr.toString()).apply();
    }
}
