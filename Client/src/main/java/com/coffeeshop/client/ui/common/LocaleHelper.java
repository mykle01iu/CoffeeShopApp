package com.coffeeshop.client.ui.common;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

/** Quản lý ngôn ngữ ứng dụng (Tiếng Việt / English) qua AppCompatDelegate. */
public final class LocaleHelper {
    public static final String LANG_VI = "vi";
    public static final String LANG_EN = "en";
    private static final String PREF = "mm_app_prefs";
    private static final String KEY_LANG = "app_language";

    private LocaleHelper() {
    }

    @NonNull
    public static String getLanguage(@NonNull Context context) {
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREF, Context.MODE_PRIVATE);
        String lang = prefs.getString(KEY_LANG, LANG_VI);
        return LANG_EN.equals(lang) ? LANG_EN : LANG_VI;
    }

    public static void setLanguage(@NonNull Context context, @NonNull String lang) {
        String normalized = LANG_EN.equals(lang) ? LANG_EN : LANG_VI;
        context.getApplicationContext()
                .getSharedPreferences(PREF, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LANG, normalized)
                .apply();
        applyLocale(normalized);
    }

    public static void applySavedLocale(@NonNull Context context) {
        applyLocale(getLanguage(context));
    }

    private static void applyLocale(@NonNull String lang) {
        LocaleListCompat desired = LocaleListCompat.forLanguageTags(lang);
        if (!desired.equals(AppCompatDelegate.getApplicationLocales())) {
            AppCompatDelegate.setApplicationLocales(desired);
        }
    }
}
