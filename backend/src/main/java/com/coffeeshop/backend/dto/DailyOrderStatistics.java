package com.coffeeshop.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailyOrderStatistics(
        LocalDate date,
        Long orderCount,
        BigDecimal revenue) {
}
