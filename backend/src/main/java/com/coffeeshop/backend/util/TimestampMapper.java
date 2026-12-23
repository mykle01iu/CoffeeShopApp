package com.coffeeshop.backend.util;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;

/**
 * Convert LocalDateTime to OffsetDateTime with Vietnam timezone.
 * Data is stored as naive datetime but represents Vietnam local time.
 */
public class TimestampMapper {
    public static OffsetDateTime toOffsetDateTime(LocalDateTime local) {
        if (local == null) return null;
        return local.atZone(VietnamTime.ZONE).toOffsetDateTime();
    }
}
