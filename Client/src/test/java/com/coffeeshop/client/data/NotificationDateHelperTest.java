package com.coffeeshop.client.data;

import org.junit.Test;

import java.util.Calendar;

import static org.junit.Assert.assertEquals;

public class NotificationDateHelperTest {

    private static long vnMillis(int year, int month, int day, int hour, int minute) {
        Calendar c = Calendar.getInstance(NotificationDateHelper.VN_TZ);
        c.set(Calendar.YEAR, year);
        c.set(Calendar.MONTH, month);
        c.set(Calendar.DAY_OF_MONTH, day);
        c.set(Calendar.HOUR_OF_DAY, hour);
        c.set(Calendar.MINUTE, minute);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    @Test
    public void groupsByVietnamTimezoneDay() {
        long now = vnMillis(2026, Calendar.DECEMBER, 21, 22, 30);
        long todayMorning = vnMillis(2026, Calendar.DECEMBER, 21, 0, 15);
        long yesterdayNight = vnMillis(2026, Calendar.DECEMBER, 20, 23, 45);
        long earlier = vnMillis(2026, Calendar.DECEMBER, 19, 14, 0);

        assertEquals(NotificationDateHelper.DateGroup.TODAY,
                NotificationDateHelper.groupOf(todayMorning, now));
        assertEquals(NotificationDateHelper.DateGroup.YESTERDAY,
                NotificationDateHelper.groupOf(yesterdayNight, now));
        assertEquals(NotificationDateHelper.DateGroup.EARLIER,
                NotificationDateHelper.groupOf(earlier, now));
    }

    @Test
    public void formatsTimeForTodayAndOlder() {
        long now = vnMillis(2026, Calendar.DECEMBER, 21, 22, 30);
        long today = vnMillis(2026, Calendar.DECEMBER, 21, 21, 5);
        long older = vnMillis(2026, Calendar.DECEMBER, 20, 18, 0);

        assertEquals("21:05", NotificationDateHelper.formatTime(today, now));
        assertEquals("20/12", NotificationDateHelper.formatTime(older, now));
    }

    @Test
    public void formatsBadgeCountWithNinePlusCap() {
        assertEquals("", NotificationDateHelper.formatBadgeCount(0));
        assertEquals("", NotificationDateHelper.formatBadgeCount(-2));
        assertEquals("3", NotificationDateHelper.formatBadgeCount(3));
        assertEquals("9", NotificationDateHelper.formatBadgeCount(9));
        assertEquals("9+", NotificationDateHelper.formatBadgeCount(10));
        assertEquals("9+", NotificationDateHelper.formatBadgeCount(42));
    }
}
