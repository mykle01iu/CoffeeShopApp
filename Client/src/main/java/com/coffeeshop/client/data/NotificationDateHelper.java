package com.coffeeshop.client.data;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Phân nhóm ngày ("Hôm nay", "Hôm qua", "Trước đó") và định dạng giờ theo Asia/Ho_Chi_Minh. */
public final class NotificationDateHelper {

    public static final TimeZone VN_TZ = TimeZone.getTimeZone("Asia/Ho_Chi_Minh");

    public enum DateGroup {
        TODAY,
        YESTERDAY,
        EARLIER
    }

    private NotificationDateHelper() { }

    public static DateGroup groupOf(long createdAtMs, long nowMs) {
        Calendar target = Calendar.getInstance(VN_TZ);
        target.setTimeInMillis(createdAtMs);

        Calendar today = Calendar.getInstance(VN_TZ);
        today.setTimeInMillis(nowMs);

        if (sameDay(target, today)) {
            return DateGroup.TODAY;
        }

        Calendar yesterday = (Calendar) today.clone();
        yesterday.add(Calendar.DAY_OF_YEAR, -1);
        if (sameDay(target, yesterday)) {
            return DateGroup.YESTERDAY;
        }
        return DateGroup.EARLIER;
    }

    public static String formatTime(long createdAtMs, long nowMs) {
        String pattern = groupOf(createdAtMs, nowMs) == DateGroup.TODAY ? "HH:mm" : "dd/MM";
        SimpleDateFormat fmt = new SimpleDateFormat(pattern, Locale.getDefault());
        fmt.setTimeZone(VN_TZ);
        return fmt.format(new Date(createdAtMs));
    }

    public static String formatBadgeCount(int unreadCount) {
        if (unreadCount <= 0) return "";
        if (unreadCount > 9) return "9+";
        return String.valueOf(unreadCount);
    }

    private static boolean sameDay(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }
}
