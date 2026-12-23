package com.coffeeshop.backend.entity;

import com.coffeeshop.backend.util.VietnamTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "vouchers", uniqueConstraints = @UniqueConstraint(name = "uk_vouchers_code", columnNames = "code"))
@Getter @Setter @NoArgsConstructor
public class Voucher {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, unique = true, length = 40) private String code;
    @Column(nullable = false, length = 150) private String title;
    @Column(length = 1000) private String description;
    @Column(name = "image_url", length = 1000) private String imageUrl;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private VoucherType type;
    @Column(name="voucher_value",precision = 15, scale = 2) private BigDecimal value;
    @Column(name = "max_discount", precision = 15, scale = 2) private BigDecimal maxDiscount;
    @Column(name = "min_order", nullable = false, precision = 15, scale = 2) private BigDecimal minOrder = BigDecimal.ZERO;
    @Column(name = "start_at", nullable = false) private LocalDateTime startAt;
    @Column(name = "end_at", nullable = false) private LocalDateTime endAt;
    @Column(name = "usage_limit") private Integer usageLimit;
    @Column(name = "usage_limit_per_user") private Integer usageLimitPerUser;
    @Column(name = "bean_cost", nullable = false) private Long beanCost = 0L;
    @Column(name = "tier_required", length = 30) private String tierRequired;
    @Column(name = "first_order_only", nullable = false) private Boolean firstOrderOnly = false;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "free_product_id") private Product freeProduct;
    @Column(nullable = false) private Boolean available = true;
    @Column(name = "created_by", length = 150) private String createdBy;
    @Column(name = "updated_by", length = 150) private String updatedBy;
    @Column(name = "created_at", nullable = false) private LocalDateTime createdAt;
    @Column(name = "updated_at", nullable = false) private LocalDateTime updatedAt;
    @PrePersist void beforeInsert() { LocalDateTime now=VietnamTime.now(); if(createdAt==null) createdAt=now; if(updatedAt==null) updatedAt=now; code=normalize(code); }
    @PreUpdate void beforeUpdate() { updatedAt=VietnamTime.now(); code=normalize(code); }
    private static String normalize(String code) { return code == null ? null : code.trim().toUpperCase(java.util.Locale.ROOT); }
}
