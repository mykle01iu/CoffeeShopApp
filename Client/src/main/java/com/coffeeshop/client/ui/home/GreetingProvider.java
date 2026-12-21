package com.coffeeshop.client.ui.home;

import android.content.Context;

import com.coffeeshop.client.R;

import java.util.Calendar;
import java.util.TimeZone;

/** Cung cấp lời chào theo giờ Việt Nam (Asia/Ho_Chi_Minh). */
public final class GreetingProvider {
    private static final TimeZone VN_TIME_ZONE = TimeZone.getTimeZone("Asia/Ho_Chi_Minh");

    private GreetingProvider() { }

    public static int getGreeting(int hourOfDay) {
        if (hourOfDay >= 5 && hourOfDay <= 10) return R.string.greeting_morning;
        if (hourOfDay >= 11 && hourOfDay <= 13) return R.string.greeting_noon;
        if (hourOfDay >= 14 && hourOfDay <= 17) return R.string.greeting_afternoon;
        if (hourOfDay >= 18 && hourOfDay <= 21) return R.string.greeting_evening;
        return R.string.greeting_night;
    }

    public static int getCurrentGreetingResId() {
        Calendar calendar = Calendar.getInstance(VN_TIME_ZONE);
        return getGreeting(calendar.get(Calendar.HOUR_OF_DAY));
    }

    public static String getCurrentGreeting(Context context) {
        return context.getString(getCurrentGreetingResId());
    }

    public static String getTodayVnDateKey() {
        Calendar c = Calendar.getInstance(VN_TIME_ZONE);
        return String.format(java.util.Locale.ROOT, "%04d%02d%02d",
                c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
    }
}
