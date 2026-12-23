package com.coffeeshop.backend.entity;

import com.coffeeshop.backend.util.VietnamTime;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "products")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    private String imageUrl;

    private String category;

    @Column(nullable = false)
    private Boolean available;

    @Column(nullable = false)
    private Boolean isNew;

    @Column(nullable = false)
    private Boolean isBestseller;

    @Column(nullable = false)
    private Boolean supportsSugar;

    @Column(nullable = false)
    private Boolean supportsIce;

    @Column(nullable = false)
    private Boolean supportsTemperature;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (available == null) {
            available = true;
        }
        if (isNew == null) isNew = false;
        if (isBestseller == null) isBestseller = false;
        if (supportsSugar == null) supportsSugar = false;
        if (supportsIce == null) supportsIce = false;
        if (supportsTemperature == null) supportsTemperature = false;

        if (createdAt == null) {
            createdAt = VietnamTime.now();
        }
    }
}
