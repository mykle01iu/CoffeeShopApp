package com.coffeeshop.backend.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record AdminStatisticsResponse(
        long totalOrders,
        BigDecimal totalRevenue,
        long totalUsers,
        long totalProducts,
        List<DailyOrderStatistics> dailyStatistics,
        BigDecimal revenueToday,
        BigDecimal revenueYesterday,
        BigDecimal revenueWeek,
        BigDecimal revenueMonth,
        long pendingOrders,
        long preparingOrders,
        long deliveringOrders,
        long completedOrders,
        long cancelledOrders,
        long newCustomers,
        long activeProducts,
        long inactiveProducts,
        long tablesInService,
        long tablesAvailable,
        Map<String,Long> membersByTier,
        long beansEarned,
        long beansSpent,
        long vouchersIssued,
        long vouchersUsed) {
    public AdminStatisticsResponse(long totalOrders, BigDecimal totalRevenue, long totalUsers, long totalProducts,
                                   List<DailyOrderStatistics> dailyStatistics) {
        this(totalOrders,totalRevenue,totalUsers,totalProducts,dailyStatistics,BigDecimal.ZERO,BigDecimal.ZERO,
                BigDecimal.ZERO,BigDecimal.ZERO,0,0,0,0,0,0,0,0,0,0,Map.of(),0,0,0,0);
    }
}
