package com.coffeeshop.backend.entity;

import com.coffeeshop.backend.util.VietnamTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Locale;
import java.util.UUID;

@Entity(name = "CoffeeOrder")
@Table(name = "orders")
@Getter
@Setter
@NoArgsConstructor
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_code", nullable = false, unique = true, length = 40)
    private String orderCode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "customer_name", length = 100)
    private String customerName;

    @Column(name = "customer_phone", length = 16)
    private String customerPhone;

    @Column(length = 20)
    private String fulfillment;

    @Column(name = "address_id")
    private Long addressId;

    @Column(name = "ship_name", length = 100)
    private String shipName;

    @Column(name = "ship_phone", length = 16)
    private String shipPhone;

    @Column(name = "ship_address", columnDefinition = "TEXT")
    private String shipAddress;

    @Column(name = "ship_note", length = 1000)
    private String shipNote;

    @Column(length = 1000)
    private String note;

    @Column(name = "table_no", length = 30)
    private String tableNo;

    @Column(name = "store_id")
    private Long storeId;

    @Column(name = "store_name", length = 120)
    private String storeName;

    @Column(name = "table_id")
    private Long tableId;

    @Column(precision = 15, scale = 2)
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(name = "shipping_fee", precision = 15, scale = 2)
    private BigDecimal shippingFee = BigDecimal.ZERO;

    @Column(name = "discount_amount", precision = 15, scale = 2)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "tier_discount", precision = 15, scale = 2)
    private BigDecimal tierDiscount = BigDecimal.ZERO;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_voucher_id")
    private UserVoucher userVoucher;

    @Column(name = "voucher_code", length = 40)
    private String voucherCode;

    @Column(name = "voucher_title", length = 150)
    private String voucherTitle;

    @Column(name = "voucher_type", length = 20)
    private String voucherType;

    @Column(name = "total_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "payment_method", length = 20)
    private String paymentMethod;

    @Column(name = "payment_status", length = 20)
    private String paymentStatus;

    @Column(name = "payment_code", unique = true, length = 40)
    private String paymentCode;

    @Column(name = "payment_expires_at")
    private LocalDateTime paymentExpiresAt;

    @Column(name = "payment_confirmed_at")
    private LocalDateTime paymentConfirmedAt;

    @Column(name = "payment_confirmed_by", length = 150)
    private String paymentConfirmedBy;

    @Column(name = "payment_reference", length = 100)
    private String paymentReference;

    @Column(name = "payment_note", length = 500)
    private String paymentNote;

    @Column(name = "refund_amount", precision = 15, scale = 2)
    private BigDecimal refundAmount;

    @Column(name = "refund_confirmed_at")
    private LocalDateTime refundConfirmedAt;

    @Column(name = "refund_confirmed_by", length = 150)
    private String refundConfirmedBy;

    @Column(name = "refund_reference", length = 100)
    private String refundReference;

    @Column(name = "refund_reason", length = 500)
    private String refundReason;

    @Column(name = "refund_idempotency_key", length = 100)
    private String refundIdempotencyKey;

    @Column(name = "cancel_reason", length = 500)
    private String cancelReason;

    @Column(name = "beans_earned", nullable = false)
    private Long beansEarned = 0L;

    @Column(name = "idempotency_key", length = 100)
    private String idempotencyKey;

    @Column(name = "request_hash", length = 64)
    private String requestHash;

    @Column
    private Integer rating;

    @Column(name = "review_text", columnDefinition = "TEXT")
    private String reviewText;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(nullable = false, length = 30)
    private String status = "PENDING";

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @Fetch(FetchMode.SUBSELECT)
    private java.util.List<OrderDetail> details = new ArrayList<>();

    public Order(User user) {
        this.user = user;
    }

    public void addDetail(OrderDetail detail) {
        detail.setOrder(this);
        details.add(detail);
    }

    public void recalculateTotal() {
        totalAmount = subtotal.add(shippingFee).subtract(discountAmount).subtract(tierDiscount);
    }

    @PrePersist
    public void prePersist() {
        if (createdAt == null) createdAt = VietnamTime.now();
        if (updatedAt == null) updatedAt = createdAt;
        if (orderCode == null) orderCode = "MM-" + UUID.randomUUID().toString().toUpperCase(Locale.ROOT);
        if (subtotal == null) subtotal = totalAmount == null ? BigDecimal.ZERO : totalAmount;
        if (shippingFee == null) shippingFee = BigDecimal.ZERO;
        if (discountAmount == null) discountAmount = BigDecimal.ZERO;
        if (tierDiscount == null) tierDiscount = BigDecimal.ZERO;
        if (totalAmount == null) totalAmount = BigDecimal.ZERO;
        if (beansEarned == null) beansEarned = 0L;
        if (paymentStatus == null) paymentStatus = "UNPAID";
        if (paymentMethod == null) paymentMethod = "CASH";
        if (status == null) status = "PENDING";
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = VietnamTime.now();
    }
}
