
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
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface OrderRepository
        extends JpaRepository<Order, Long> {

    @EntityGraph(attributePaths = {"user", "details", "details.toppings"})
    Optional<Order> findByUser_IdAndIdempotencyKey(Long userId, String idempotencyKey);

    @EntityGraph(attributePaths = {"user", "details", "details.toppings"})
    Optional<Order> findByIdAndUser_Id(Long id, Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {"user", "details", "details.toppings"})
    @Query("SELECT o FROM CoffeeOrder o WHERE o.id = :id AND o.user.id = :userId")
    Optional<Order> findByIdAndUser_IdForReview(@Param("id") Long id, @Param("userId") Long userId);

    @EntityGraph(attributePaths = {"user", "details", "details.toppings"})
    Optional<Order> findByOrderCode(String orderCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM CoffeeOrder o WHERE o.paymentCode = :code")
    Optional<Order> findByPaymentCodeForUpdate(@Param("code") String code);

    boolean existsByStoreId(Long storeId);
    boolean existsByTableId(Long tableId);
    boolean existsByUser_IdAndStatusNotIn(Long userId, List<String> statuses);

    @EntityGraph(attributePaths = {"user", "details", "details.toppings"})
    List<Order> findAllByTableIdOrderByCreatedAtDesc(Long tableId);

    @Query("SELECT COUNT(o) FROM CoffeeOrder o WHERE o.tableId = :tableId AND UPPER(o.status) NOT IN ('COMPLETED', 'CANCELLED')")
    long countActiveByTableId(@Param("tableId") Long tableId);

    // Ngay 6: Lay don hang cua User
        @EntityGraph(attributePaths = {"user", "details"})
        List<Order> findByUser_IdOrderByCreatedAtDesc(
        Long userId
        );

    // Ngay 6: Lay tat ca don hang cho Admin
        @EntityGraph(attributePaths = {"user", "details"})
        List<Order> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"user"})
    @Query("SELECT o FROM CoffeeOrder o WHERE "
            + "(:status IS NULL OR UPPER(o.status) = UPPER(:status)) AND "
            + "(:fromDate IS NULL OR o.createdAt >= :fromDate) AND "
            + "(:toDateExclusive IS NULL OR o.createdAt < :toDateExclusive)")
    Page<Order> searchAllOrders(@Param("status") String status,
                                @Param("fromDate") LocalDateTime fromDate,
                                @Param("toDateExclusive") LocalDateTime toDateExclusive,
                                Pageable pageable);

    @EntityGraph(attributePaths = {"user"})
    Page<Order> findByUser_Id(Long userId, Pageable pageable);

    // Ngay 7: Khoa don hang trong luc cap nhat trang thai
        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("SELECT o FROM CoffeeOrder o WHERE o.id = :id")
        Optional<Order> findByIdForStatusUpdate(
        @Param("id") Long id
        );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM CoffeeOrder o WHERE o.id = :id")
    Optional<Order> findByIdForPaymentUpdate(@Param("id") Long id);

    long countByStatus(String status);

    @Query("select coalesce(sum(o.totalAmount),0) from CoffeeOrder o where upper(o.status)= 'COMPLETED' and upper(o.paymentStatus)= 'PAID' and o.createdAt>=:start and o.createdAt<:end")
    BigDecimal sumCompletedPaidBetween(@Param("start") LocalDateTime start,@Param("end") LocalDateTime end);

    @Query("select coalesce(sum(o.refundAmount),0) from CoffeeOrder o where upper(o.paymentStatus)= 'REFUNDED' and o.createdAt>=:start and o.createdAt<:end")
    BigDecimal sumRefundedBetween(@Param("start") LocalDateTime start,@Param("end") LocalDateTime end);

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM CoffeeOrder o WHERE UPPER(o.status) <> 'CANCELLED'")
    BigDecimal sumRevenueExcludingCancelled();

    @Query("select d.productId, sum(d.quantity) from CoffeeOrder o join o.details d " +
            "where upper(o.status)= 'COMPLETED' and upper(o.paymentStatus)= 'PAID' " +
            "and o.createdAt >= :since group by d.productId order by sum(d.quantity) desc")
    List<Object[]> findTopSellingSince(@Param("since") java.time.LocalDateTime since);

    @Query("select count(distinct o.id) from CoffeeOrder o join o.details d "
            + "where d.productId = :productId and o.rating is not null")
    long countReviewsForProduct(@Param("productId") Long productId);

    @Query(value = "select coalesce(avg(product_reviews.rating), 0) from ("
            + "select distinct o.id, o.rating from orders o join order_details d on d.order_id = o.id "
            + "where d.product_id = :productId and o.rating is not null) product_reviews", nativeQuery = true)
    Double averageRatingForProduct(@Param("productId") Long productId);

    @Query(value = "select distinct o.id as orderId, o.rating as rating, o.reviewText as comment, o.reviewedAt as reviewedAt "
            + "from CoffeeOrder o join o.details d where d.productId = :productId and o.rating is not null "
            + "order by o.reviewedAt desc, o.id desc",
            countQuery = "select count(distinct o.id) from CoffeeOrder o join o.details d "
                    + "where d.productId = :productId and o.rating is not null")
    Page<ProductReviewProjection> findProductReviews(@Param("productId") Long productId, Pageable pageable);

    interface ProductReviewProjection {
        Long getOrderId();
        Integer getRating();
        String getComment();
        java.time.LocalDateTime getReviewedAt();
    }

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
