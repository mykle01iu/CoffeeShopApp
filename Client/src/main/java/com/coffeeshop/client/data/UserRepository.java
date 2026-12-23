package com.coffeeshop.client.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.coffeeshop.client.data.remote.dto.UserProfileDto;
import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.model.UserProfile;

import java.util.Locale;

/** Cache cục bộ hồ sơ người dùng; nguồn dữ liệu chính là Backend API (/api/users/me). */
public final class UserRepository {
    private static final String PREF_PREFIX = "moc_mien_user_profile_";
    private static final String LEGACY_PREF_NAME = "moc_mien_user_profile";

    private UserRepository() { }

    private static SharedPreferences prefs(Context context) {
        Context app = context.getApplicationContext();
        long userId = com.coffeeshop.client.ui.common.AvatarProvider.getCurrentUserId(app);
        if (userId > 0L) {
            return app.getSharedPreferences(PREF_PREFIX + "id_" + userId, Context.MODE_PRIVATE);
        }
        String email = SessionManager.getEmail(app);
        String suffix = (email == null || email.trim().isEmpty())
                ? "guest"
                : email.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_");
        return app.getSharedPreferences(PREF_PREFIX + suffix, Context.MODE_PRIVATE);
    }

    public static UserProfile getProfile(Context context) {
        SharedPreferences prefs = prefs(context);
        String name = prefs.getString("name", "");
        String phone = prefs.getString("phone", "");
        String email = prefs.getString("email", "");
        String birthday = prefs.getString("birthday", "");
        String gender = prefs.getString("gender", "");
        String avatarUri = prefs.getString("avatarUri", "");
        int points = prefs.getInt("points", 0);
        String tier = prefs.getString("tier", "");

        return new UserProfile(name, phone, email, birthday, gender, avatarUri, points, tier);
    }

    public static void saveProfile(Context context, UserProfile profile) {
        if (profile == null) return;
        prefs(context).edit()
                .putString("name", profile.name == null ? "" : profile.name)
                .putString("phone", profile.phone == null ? "" : profile.phone)
                .putString("email", profile.email == null ? "" : profile.email)
                .putString("birthday", profile.birthday == null ? "" : profile.birthday)
                .putString("gender", profile.gender == null ? "" : profile.gender)
                .putString("avatarUri", profile.avatarUri == null ? "" : profile.avatarUri)
                .putInt("points", profile.points)
                .putString("tier", profile.tier == null ? "" : profile.tier)
                .apply();
    }

    public static void cacheFromDto(Context context, UserProfileDto dto) {
        if (context == null || dto == null) return;
        UserProfile existing = getProfile(context);
        String name = dto.name != null ? dto.name.trim() : "";
        String phone = dto.phone != null ? dto.phone.trim() : "";
        String email = dto.email != null ? dto.email.trim() : SessionManager.getEmail(context);
        String birthday = formatBirthdayDisplay(dto.birthday);
        String gender = formatGenderDisplay(dto.gender);
        String avatarUri = (dto.avatarUrl != null && !dto.avatarUrl.trim().isEmpty())
                ? dto.avatarUrl.trim()
                : existing.avatarUri;
        saveProfile(context, new UserProfile(
                name, phone, email, birthday, gender, avatarUri, existing.points, existing.tier));
    }

    public static void clearCache(Context context) {
        if (context == null) return;
        Context app = context.getApplicationContext();
        long userId = com.coffeeshop.client.ui.common.AvatarProvider.getCurrentUserId(app);
        if (userId > 0L) {
            app.getSharedPreferences(PREF_PREFIX + "id_" + userId, Context.MODE_PRIVATE)
                    .edit().clear().apply();
        }
        String email = SessionManager.getEmail(app);
        if (email != null && !email.trim().isEmpty()) {
            String suffix = email.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_");
            app.getSharedPreferences(PREF_PREFIX + suffix, Context.MODE_PRIVATE)
                    .edit().clear().apply();
        }
        app.getSharedPreferences(PREF_PREFIX + "guest", Context.MODE_PRIVATE)
                .edit().clear().apply();
        app.getSharedPreferences(LEGACY_PREF_NAME, Context.MODE_PRIVATE)
                .edit().clear().apply();
    }

    public static String formatBirthdayDisplay(String raw) {
        if (raw == null) return "";
        String s = raw.trim();
        if (s.isEmpty()) return "";
        if (s.matches("\\d{4}-\\d{2}-\\d{2}.*")) {
            String datePart = s.substring(0, 10);
            String[] p = datePart.split("-");
            if (p.length == 3) return p[2] + "/" + p[1] + "/" + p[0];
        }
        if (s.matches("\\d{2}/\\d{2}/\\d{4}")) return s;
        return "";
    }

    public static String formatGenderDisplay(String raw) {
        if (raw == null) return "";
        String upper = raw.trim().toUpperCase(Locale.ROOT);
        if (upper.isEmpty()) return "";
        switch (upper) {
            case "MALE":
            case "NAM":
                return "Nam";
            case "FEMALE":
            case "NỮ":
            case "NU":
                return "Nữ";
            case "OTHER":
            case "PREFER_NOT_TO_SAY":
            case "KHÁC":
            case "KHAC":
                return "Khác";
            default:
                return "";
        }
    }
}
