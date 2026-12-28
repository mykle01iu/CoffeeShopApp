package com.coffeeshop.client.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;

import com.coffeeshop.client.data.remote.ApiClient;
import com.coffeeshop.client.data.remote.ApiErrors;
import com.coffeeshop.client.data.remote.dto.NotificationDtos;
import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.model.AppNotification;
import com.coffeeshop.client.model.NotificationType;
import com.coffeeshop.client.ui.common.NetworkUtils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Kho thông báo đồng bộ từ Backend API (/api/me/notifications).
 */
public class RemoteNotificationRepository implements NotificationRepository {

    public static final int PAGE_SIZE = 15;
    private static final String PREF_NAME = "mm_notifications";
    private static final String KEY_ITEMS = "items_json";
    private static final String KEY_READ_IDS = "read_ids";
    private static final String KEY_REMOTE_UNREAD = "remote_unread_count";
    private static final Set<String> IN_FLIGHT_READ_IDS = Collections.synchronizedSet(new HashSet<>());
    private static volatile boolean IN_FLIGHT_MARK_ALL = false;
    private static volatile Runnable onPendingUpdatesSettled;

    public static boolean hasPendingUpdates() {
        return IN_FLIGHT_MARK_ALL || !IN_FLIGHT_READ_IDS.isEmpty();
    }

    public static void setOnPendingUpdatesSettled(Runnable listener) {
        onPendingUpdatesSettled = listener;
    }

    private static void notifyIfSettled() {
        if (!hasPendingUpdates()) {
            Runnable listener = onPendingUpdatesSettled;
            if (listener != null) listener.run();
        }
    }

    public interface SyncCallback {
        void onSynced();
        void onError(String message);
    }

    private final Context appContext;
    private final SharedPreferences prefs;

    public RemoteNotificationRepository(Context context) {
        this.appContext = context.getApplicationContext();
        String email = SessionManager.getEmail(appContext);
        String suffix = (email == null || email.trim().isEmpty())
                ? "guest"
                : email.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_");
        this.prefs = appContext.getSharedPreferences(PREF_NAME + "_" + suffix, Context.MODE_PRIVATE);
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

    public boolean hasCachedRemoteUnreadCount() {
        return prefs.getInt(KEY_REMOTE_UNREAD, -1) >= 0;
    }

    public int getEffectiveUnreadCount() {
        if (SessionManager.isLoggedIn(appContext)) {
            int remote = prefs.getInt(KEY_REMOTE_UNREAD, -1);
            if (remote >= 0) return remote;
        }
        return getUnreadCount();
    }

    public void setCachedRemoteUnreadCount(int count) {
        int normalized = Math.max(0, count);
        prefs.edit().putInt(KEY_REMOTE_UNREAD, normalized).apply();
        if (normalized == 0) {
            List<AppNotification> list = loadAll();
            Set<String> readIds = new HashSet<>(prefs.getStringSet(KEY_READ_IDS, Collections.emptySet()));
            boolean changed = false;
            for (int i = 0; i < list.size(); i++) {
                AppNotification n = list.get(i);
                readIds.add(n.id);
                if (!n.read) {
                    list.set(i, n.withRead(true));
                    changed = true;
                }
            }
            prefs.edit().putStringSet(KEY_READ_IDS, readIds).apply();
            if (changed) saveAll(list);
        }
    }

    @Override
    public void markRead(String id) {
        if (id == null || id.isEmpty()) return;
        Set<String> readIds = new HashSet<>(prefs.getStringSet(KEY_READ_IDS, Collections.emptySet()));
        boolean added = readIds.add(id);
        if (added) {
            prefs.edit().putStringSet(KEY_READ_IDS, readIds).apply();
        }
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
        if (added || changed) {
            int cached = prefs.getInt(KEY_REMOTE_UNREAD, -1);
            if (cached > 0) {
                prefs.edit().putInt(KEY_REMOTE_UNREAD, cached - 1).apply();
            }
        }
        try {
            long remoteId = Long.parseLong(id);
            if (remoteId > 0 && SessionManager.isLoggedIn(appContext) && NetworkUtils.isOnline(appContext)) {
                IN_FLIGHT_READ_IDS.add(id);
                ApiClient.get(appContext).markNotificationRead(remoteId).enqueue(new Callback<Void>() {
                    @Override public void onResponse(Call<Void> c, Response<Void> r) {
                        IN_FLIGHT_READ_IDS.remove(id);
                        if (!r.isSuccessful() && added) {
                            rollbackLocalRead(id);
                        }
                        notifyIfSettled();
                    }
                    @Override public void onFailure(Call<Void> c, Throwable t) {
                        IN_FLIGHT_READ_IDS.remove(id);
                        if (added) {
                            rollbackLocalRead(id);
                        }
                        notifyIfSettled();
                    }
                });
            }
        } catch (NumberFormatException ignored) { }
    }

    private void rollbackLocalRead(String id) {
        Set<String> readIds = new HashSet<>(prefs.getStringSet(KEY_READ_IDS, Collections.emptySet()));
        readIds.remove(id);
        int cached = prefs.getInt(KEY_REMOTE_UNREAD, -1);
        SharedPreferences.Editor editor = prefs.edit().putStringSet(KEY_READ_IDS, readIds);
        if (cached >= 0) {
            editor.putInt(KEY_REMOTE_UNREAD, cached + 1);
        }
        editor.apply();
        List<AppNotification> list = loadAll();
        boolean changed = false;
        for (int i = 0; i < list.size(); i++) {
            AppNotification n = list.get(i);
            if (id.equals(n.id) && n.read) {
                list.set(i, n.withRead(false));
                changed = true;
            }
        }
        if (changed) saveAll(list);
    }

    @Override
    public void markAllRead() {
        List<AppNotification> list = loadAll();
        Set<String> readIds = new HashSet<>(prefs.getStringSet(KEY_READ_IDS, Collections.emptySet()));
        boolean changed = false;
        for (int i = 0; i < list.size(); i++) {
            AppNotification n = list.get(i);
            readIds.add(n.id);
            if (!n.read) {
                list.set(i, n.withRead(true));
                changed = true;
            }
        }
        prefs.edit().putStringSet(KEY_READ_IDS, readIds).putInt(KEY_REMOTE_UNREAD, 0).apply();
        if (changed) saveAll(list);
        if (SessionManager.isLoggedIn(appContext) && NetworkUtils.isOnline(appContext)) {
            IN_FLIGHT_MARK_ALL = true;
            ApiClient.get(appContext).markAllNotificationsRead().enqueue(new Callback<Void>() {
                @Override public void onResponse(Call<Void> c, Response<Void> r) {
                    IN_FLIGHT_MARK_ALL = false;
                    notifyIfSettled();
                }
                @Override public void onFailure(Call<Void> c, Throwable t) {
                    IN_FLIGHT_MARK_ALL = false;
                    notifyIfSettled();
                }
            });
        }
    }

    public void syncFromServer(Runnable onSynced) {
        syncFromServer(new SyncCallback() {
            @Override public void onSynced() {
                if (onSynced != null) onSynced.run();
            }
            @Override public void onError(String message) { }
        });
    }

    public void syncFromServer(SyncCallback callback) {
        if (!SessionManager.isLoggedIn(appContext)) {
            if (callback != null) callback.onError("Vui lòng đăng nhập để xem thông báo.");
            return;
        }
        if (!NetworkUtils.isOnline(appContext)) {
            if (callback != null) callback.onError("Không có kết nối mạng.");
            return;
        }
        ApiClient.get(appContext)
                .getMyNotifications(0, 50)
                .enqueue(new Callback<NotificationDtos.SpringPageDto<NotificationDtos.NotificationItemDto>>() {
                    @Override
                    public void onResponse(
                            Call<NotificationDtos.SpringPageDto<NotificationDtos.NotificationItemDto>> call,
                            Response<NotificationDtos.SpringPageDto<NotificationDtos.NotificationItemDto>> response) {
                        if (!response.isSuccessful() || response.body() == null || response.body().content == null) {
                            if (callback != null) {
                                callback.onError(ApiErrors.fromResponse(response, "Không tải được thông báo"));
                            }
                            return;
                        }
                        Set<String> readIds = new HashSet<>(prefs.getStringSet(KEY_READ_IDS, Collections.emptySet()));
                        List<AppNotification> remote = new ArrayList<>();
                        for (NotificationDtos.NotificationItemDto dto : response.body().content) {
                            if (dto == null || dto.id == null) continue;
                            String idStr = String.valueOf(dto.id);
                            NotificationType t;
                            try {
                                t = dto.type == null ? NotificationType.NEWS
                                        : NotificationType.valueOf(dto.type.trim().toUpperCase(Locale.ROOT));
                            } catch (IllegalArgumentException e) {
                                t = NotificationType.NEWS;
                            }
                            boolean isRead = IN_FLIGHT_MARK_ALL
                                    || IN_FLIGHT_READ_IDS.contains(idStr)
                                    || readIds.contains(idStr)
                                    || Boolean.TRUE.equals(dto.read);
                            if (isRead) readIds.add(idStr);
                            long createdMs = parseCreatedAtMs(dto.createdAt);
                            remote.add(new AppNotification(
                                    idStr, t, dto.title, dto.body, dto.link,
                                    createdMs, isRead));
                        }
                        prefs.edit().putStringSet(KEY_READ_IDS, readIds).apply();
                        saveAll(remote);
                        if (!hasPendingUpdates()) {
                            ApiClient.get(appContext).getUnreadNotificationCount()
                                    .enqueue(new Callback<NotificationDtos.UnreadCountDto>() {
                                        @Override
                                        public void onResponse(Call<NotificationDtos.UnreadCountDto> c,
                                                               Response<NotificationDtos.UnreadCountDto> r) {
                                            if (r.isSuccessful() && r.body() != null && !hasPendingUpdates()) {
                                                long count = Math.max(r.body().unreadCount, r.body().count);
                                                setCachedRemoteUnreadCount((int) Math.min(Integer.MAX_VALUE, Math.max(0L, count)));
                                            }
                                            if (callback != null) callback.onSynced();
                                        }

                                        @Override
                                        public void onFailure(Call<NotificationDtos.UnreadCountDto> c, Throwable t) {
                                            if (callback != null) callback.onSynced();
                                        }
                                    });
                        } else if (callback != null) {
                            callback.onSynced();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<NotificationDtos.SpringPageDto<NotificationDtos.NotificationItemDto>> call,
                            Throwable t) {
                        if (callback != null) callback.onError(ApiErrors.fromFailure(t));
                    }
                });
    }

    private static long parseCreatedAtMs(String iso) {
        if (iso == null || iso.trim().isEmpty()) return System.currentTimeMillis();
        String s = iso.trim();
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("^(\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2})\\.(\\d+)(.*)$")
                .matcher(s);
        if (m.matches()) {
            String frac = (m.group(2) + "000").substring(0, 3);
            s = m.group(1) + "." + frac + m.group(3);
        }
        java.util.TimeZone vnTz = java.util.TimeZone.getTimeZone("Asia/Ho_Chi_Minh");
        String[] patterns = {
                "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd'T'HH:mm:ss.SSS",
                "yyyy-MM-dd'T'HH:mm:ss",
                "yyyy-MM-dd"
        };
        for (String pattern : patterns) {
            try {
                java.text.SimpleDateFormat inFmt = new java.text.SimpleDateFormat(pattern, Locale.ROOT);
                inFmt.setTimeZone(pattern.endsWith("'Z'") ? java.util.TimeZone.getTimeZone("UTC") : vnTz);
                inFmt.setLenient(false);
                java.util.Date d = inFmt.parse(s);
                if (d != null) return d.getTime();
            } catch (java.text.ParseException ignored) { }
        }
        return System.currentTimeMillis();
    }

    @Override
    public void addLocalNotification(NotificationType type, String title, String body, String link) {
        List<AppNotification> list = loadAll();
        String id = "local_" + System.currentTimeMillis() + "_" + list.size();
        list.add(0, new AppNotification(id, type, title, body, link, System.currentTimeMillis(), false));
        saveAll(list);
    }

    private List<AppNotification> loadAll() {
        String raw = prefs.getString(KEY_ITEMS, "[]");
        List<AppNotification> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String id = o.optString("id", "");
                NotificationType type;
                try {
                    type = NotificationType.valueOf(o.optString("type", "NEWS"));
                } catch (IllegalArgumentException e) {
                    type = NotificationType.NEWS;
                }
                list.add(new AppNotification(
                        id, type,
                        o.optString("title", ""),
                        o.optString("body", ""),
                        o.optString("link", "home"),
                        o.optLong("createdAt", System.currentTimeMillis()),
                        o.optBoolean("read", false)
                ));
            }
        } catch (JSONException ignored) { }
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
            } catch (JSONException ignored) { }
        }
        prefs.edit().putString(KEY_ITEMS, arr.toString()).apply();
    }
}
