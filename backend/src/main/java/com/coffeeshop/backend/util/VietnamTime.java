package com.coffeeshop.backend.util;

import java.time.LocalDateTime;
import java.time.ZoneId;

/** Provides wall-clock timestamps in the timezone used by the database schema. */
public final class VietnamTime {
    public static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private VietnamTime() { }

    public static LocalDateTime now() {
        return LocalDateTime.now(ZONE);
    }
}
