package com.coffeeshop.backend.entity;

import com.coffeeshop.backend.util.VietnamTime;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "tiers", uniqueConstraints = @UniqueConstraint(name = "uk_tiers_code", columnNames = "code"))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Tier {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 30)
    private String code;
    @Column(nullable = false, length = 100)
    private String name;
    @Column(name = "min_beans", nullable = false)
    private Long minBeans;
    @Column(name = "keep_beans", nullable = false)
    private Long keepBeans;
    @Column(name = "earn_multiplier", nullable = false, precision = 8, scale = 4)
    private BigDecimal earnMultiplier;
    @Column(name = "discount_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal discountPercent;
    @Column(name = "free_ship_per_month", nullable = false)
    private Integer freeShipPerMonth;
    @Column(length = 500)
    private String description;
    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;
    @Column(nullable = false)
    private Boolean available;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist void beforeInsert() {
        LocalDateTime now = VietnamTime.now();
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
        if (available == null) available = true;
    }
    @PreUpdate void beforeUpdate() { updatedAt = VietnamTime.now(); }
}
