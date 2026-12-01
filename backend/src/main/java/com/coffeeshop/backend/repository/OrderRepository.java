
package com.coffeeshop.backend.repository;

import com.coffeeshop.backend.entity.Order;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.math.BigDecimal;
import java.util.List;
import java.time.LocalDate;

public interface OrderRepository
        extends JpaRepository<Order, Long> {

    // Ngay 6: Lay don hang cua User
        @EntityGraph(attributePaths = {"user", "details"})
        List<Order> findByUser_IdOrderByCreatedAtDesc(
        Long userId
        );

    // Ngay 6: Lay tat ca don hang cho Admin
        @EntityGraph(attributePaths = {"user", "details"})
        List<Order> findAllByOrderByCreatedAtDesc();

    // Ngay 7: Khoa don hang trong luc cap nhat trang thai
        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("SELECT o FROM CoffeeOrder o WHERE o.id = :id")
        Optional<Order> findByIdForStatusUpdate(
        @Param("id") Long id
        );

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM CoffeeOrder o WHERE UPPER(o.status) <> 'CANCELLED'")
    BigDecimal sumRevenueExcludingCancelled();

    @Query(value = "SELECT DATE(created_at) AS date, COUNT(*) AS orderCount, "
            + "COALESCE(SUM(CASE WHEN UPPER(status) <> 'CANCELLED' "
            + "THEN total_amount ELSE 0 END), 0) AS revenue "
            + "FROM orders GROUP BY DATE(created_at) ORDER BY DATE(created_at)",
            nativeQuery = true)
    List<DailyOrderStatisticsProjection> findDailyStatistics();

    interface DailyOrderStatisticsProjection {
        LocalDate getDate();

        Long getOrderCount();

        BigDecimal getRevenue();
    }
}
