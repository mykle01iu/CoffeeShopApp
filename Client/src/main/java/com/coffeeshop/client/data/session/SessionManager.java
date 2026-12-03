package com.coffeeshop.client.data.session;

import android.content.Context;
import android.content.SharedPreferences;

/** Lưu phiên đăng nhập thật (JWT từ backend) trong SharedPreferences. */
public final class SessionManager {
    private static final String PREFS = "moc_mien_api_session";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_NAME = "name";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_ROLE = "role";
    private static final String KEY_EXPIRED = "session_expired";

    private SessionManager() { }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static void save(Context context, String token, String name, String email, String role) {
        prefs(context).edit()
                .putString(KEY_TOKEN, token)
                .putString(KEY_NAME, name)
                .putString(KEY_EMAIL, email)
                .putString(KEY_ROLE, role)
                .apply();
    }

    public static boolean isLoggedIn(Context context) {
        String token = getToken(context);
        return token != null && !token.isEmpty();
    }

    public static String getToken(Context context) { return prefs(context).getString(KEY_TOKEN, null); }
    public static String getName(Context context) { return prefs(context).getString(KEY_NAME, ""); }
    public static String getEmail(Context context) { return prefs(context).getString(KEY_EMAIL, ""); }
    public static String getRole(Context context) { return prefs(context).getString(KEY_ROLE, ""); }

    public static void updateName(Context context, String name) {
        prefs(context).edit().putString(KEY_NAME, name == null ? "" : name).apply();
    }

    public static void markExpired(Context context, boolean expired) { prefs(context).edit().putBoolean(KEY_EXPIRED, expired).apply(); }

    public static boolean consumeExpired(Context context) {
        SharedPreferences preferences = prefs(context);
        boolean expired = preferences.getBoolean(KEY_EXPIRED, false);
        if (expired) preferences.edit().remove(KEY_EXPIRED).apply();
        return expired;
    }

    public static void clear(Context context) {
        prefs(context).edit().clear().apply();
    }
}
