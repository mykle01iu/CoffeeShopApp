package com.coffeeshop.client.ui.common;

import android.content.Context;
import android.content.SharedPreferences;
import android.widget.ImageView;
import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;
import com.bumptech.glide.Glide;
import com.coffeeshop.client.R;
import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.loyalty.MemberTier;
import java.util.Locale;

/**
 * Nguồn duy nhất quyết định ảnh đại diện và màu viền hạng cho người dùng.
 * // TODO: chờ BE trả avatarUrl + API upload ảnh
 * // TODO: chờ BE trả trường xưng hô trong API hồ sơ
 */
public final class AvatarProvider {

    private static final String PREFS = "moc_mien_avatar_prefs";
    private static final String KEY_SALUTATION_PREFIX = "salutation_";
    private static final String KEY_AVATAR_URL_PREFIX = "avatar_url_";
    private static final String KEY_USER_ID = "current_user_id";

    public static final String SALUTATION_ANH = "ANH";
    public static final String SALUTATION_CHI = "CHI";

    public static final int RING_GUEST = 0xFFE2D4C4;
    public static final int RING_HAT_MAM = 0xFFC9A584;
    public static final int RING_CHOI_NON = 0xFF8CB66E;
    public static final int RING_LA_XANH = 0xFF3F8A5A;
    public static final int RING_HOA_GAO = 0xFFD2463C;

    private AvatarProvider() { }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    @Nullable
    public static String normalizeSalutation(@Nullable String raw) {
        if (raw == null) return null;
        String clean = raw.trim().toLowerCase(Locale.ROOT);
        if (clean.isEmpty()) return null;
        if (clean.equals("chi") || clean.equals("chị")
                || clean.equals("female") || clean.equals("nu") || clean.equals("nữ")) {
            return SALUTATION_CHI;
        }
        if (clean.equals("anh") || clean.equals("male") || clean.equals("nam")) {
            return SALUTATION_ANH;
        }
        return null;
    }

    public static void saveCurrentUserId(Context context, @Nullable Long userId) {
        if (context == null || userId == null || userId <= 0L) return;
        prefs(context).edit().putLong(KEY_USER_ID, userId).apply();
    }

    public static void clearCurrentUserId(Context context) {
        if (context == null) return;
        prefs(context).edit().remove(KEY_USER_ID).apply();
    }

    @Nullable
    public static String toBackendGender(@Nullable String raw) {
        if (raw == null) return null;
        String clean = raw.trim().toLowerCase(Locale.ROOT);
        if (clean.equals("chi") || clean.equals("chị")
                || clean.equals("nu") || clean.equals("nữ") || clean.equals("female")) {
            return "FEMALE";
        }
        if (clean.equals("anh") || clean.equals("nam") || clean.equals("male")) {
            return "MALE";
        }
        if (clean.equals("khac") || clean.equals("khác") || clean.equals("other")) {
            return "OTHER";
        }
        return null;
    }

    public static void saveSalutation(Context context, @Nullable String userKey, @Nullable String rawSalutation) {
        if (context == null) return;
        String normalized = normalizeSalutation(rawSalutation);
        if (normalized == null) return;
        SharedPreferences.Editor editor = prefs(context).edit();
        if (userKey != null && !userKey.trim().isEmpty()) {
            editor.putString(KEY_SALUTATION_PREFIX + userKey.trim().toLowerCase(Locale.ROOT), normalized);
        }
        String email = SessionManager.getEmail(context);
        if (email != null && !email.trim().isEmpty()) {
            editor.putString(KEY_SALUTATION_PREFIX + email.trim().toLowerCase(Locale.ROOT), normalized);
        }
        long userId = prefs(context).getLong(KEY_USER_ID, -1L);
        if (userId > 0L) {
            editor.putString(KEY_SALUTATION_PREFIX + userId, normalized);
        }
        editor.apply();
    }

    public static void saveSalutationForIdAndEmail(
            Context context, @Nullable Long userId, @Nullable String email, @Nullable String rawSalutation) {
        if (context == null) return;
        String normalized = normalizeSalutation(rawSalutation);
        if (normalized == null) return;
        SharedPreferences.Editor editor = prefs(context).edit();
        if (userId != null && userId > 0L) {
            editor.putString(KEY_SALUTATION_PREFIX + userId, normalized);
        }
        if (email != null && !email.trim().isEmpty()) {
            editor.putString(KEY_SALUTATION_PREFIX + email.trim().toLowerCase(Locale.ROOT), normalized);
        }
        editor.apply();
    }

    public static String getSalutation(Context context) {
        if (context == null) return SALUTATION_ANH;
        SharedPreferences p = prefs(context);
        long userId = p.getLong(KEY_USER_ID, -1L);
        if (userId > 0L) {
            String byId = p.getString(KEY_SALUTATION_PREFIX + userId, null);
            if (byId != null) return byId;
        }
        String email = SessionManager.getEmail(context);
        if (email != null && !email.trim().isEmpty()) {
            String byEmail = p.getString(KEY_SALUTATION_PREFIX + email.trim().toLowerCase(Locale.ROOT), null);
            if (byEmail != null) return byEmail;
        }
        String phone = SessionManager.getPhone(context);
        if (phone != null && !phone.trim().isEmpty()) {
            String byPhone = p.getString(KEY_SALUTATION_PREFIX + phone.trim().toLowerCase(Locale.ROOT), null);
            if (byPhone != null) return byPhone;
        }
        return SALUTATION_ANH;
    }

    public static void saveAvatarUrl(Context context, @Nullable Long userId, @Nullable String email, @Nullable String url) {
        if (context == null) return;
        String clean = url == null ? "" : url.trim();
        SharedPreferences.Editor editor = prefs(context).edit();
        if (userId != null && userId > 0L) {
            editor.putString(KEY_AVATAR_URL_PREFIX + userId, clean);
        }
        if (email != null && !email.trim().isEmpty()) {
            editor.putString(KEY_AVATAR_URL_PREFIX + email.trim().toLowerCase(Locale.ROOT), clean);
        }
        editor.apply();
    }

    @Nullable
    public static String getAvatarUrl(Context context) {
        if (context == null) return null;
        SharedPreferences p = prefs(context);
        long userId = p.getLong(KEY_USER_ID, -1L);
        if (userId > 0L) {
            String byId = p.getString(KEY_AVATAR_URL_PREFIX + userId, null);
            if (byId != null && !byId.isEmpty()) return byId;
        }
        String email = SessionManager.getEmail(context);
        if (email != null && !email.trim().isEmpty()) {
            String byEmail = p.getString(KEY_AVATAR_URL_PREFIX + email.trim().toLowerCase(Locale.ROOT), null);
            if (byEmail != null && !byEmail.isEmpty()) return byEmail;
        }
        return null;
    }

    @DrawableRes
    public static int defaultDrawableFor(@Nullable String salutation) {
        return SALUTATION_CHI.equals(normalizeSalutation(salutation))
                ? R.drawable.avatar_default_female
                : R.drawable.avatar_default_male;
    }

    public static int tierRingColor(boolean loggedIn, int beansBalance) {
        if (!loggedIn) return RING_GUEST;
        MemberTier tier = MemberTier.tierOf(beansBalance);
        switch (tier) {
            case CHOI_NON:
                return RING_CHOI_NON;
            case LA_XANH:
                return RING_LA_XANH;
            case HOA_GAO:
                return RING_HOA_GAO;
            case HAT_MAM:
            default:
                return RING_HAT_MAM;
        }
    }

    public static void bindNavAvatar(
            Context context,
            ImageView imageView,
            boolean loggedIn,
            @Nullable String avatarUrl,
            @Nullable String salutation) {
        if (!loggedIn) {
            Glide.with(imageView).clear(imageView);
            imageView.setImageResource(R.drawable.avatar_default_male);
            return;
        }
        int fallbackRes = defaultDrawableFor(salutation);
        if (avatarUrl != null && !avatarUrl.trim().isEmpty()) {
            Glide.with(imageView)
                    .load(avatarUrl.trim())
                    .placeholder(fallbackRes)
                    .error(fallbackRes)
                    .circleCrop()
                    .into(imageView);
        } else {
            Glide.with(imageView).clear(imageView);
            imageView.setImageResource(fallbackRes);
        }
    }
}
