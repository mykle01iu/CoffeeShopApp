package com.coffeeshop.backend.dto;

import java.math.BigDecimal;
import java.util.List;

public record AdminStatisticsResponse(
        long totalOrders,
        BigDecimal totalRevenue,
        long totalUsers,
        long totalProducts,
        List<DailyOrderStatistics> dailyStatistics) {
}
