package com.coffeeshop.backend.util;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;

/**
 * Convert LocalDateTime to OffsetDateTime with Vietnam timezone.
 * Data is stored as naive datetime but represents Vietnam local time.
 */
public class TimestampMapper {
    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");

    public static OffsetDateTime toOffsetDateTime(LocalDateTime local) {
        if (local == null) return null;
        return local.atZone(VIETNAM).toOffsetDateTime();
    }
}
