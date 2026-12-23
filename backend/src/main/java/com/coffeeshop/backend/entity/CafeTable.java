package com.coffeeshop.backend.entity;

import com.coffeeshop.backend.util.VietnamTime;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "cafe_tables", uniqueConstraints = {
        @UniqueConstraint(name = "uk_cafe_tables_store_number", columnNames = {"store_id", "table_number"}),
        @UniqueConstraint(name = "uk_cafe_tables_qr_code", columnNames = "qr_code")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CafeTable {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;
    @Column(name = "table_number", nullable = false, length = 30)
    private String tableNumber;
    @Column(name = "table_name", length = 100)
    private String tableName;
    @Column(nullable = false)
    private Integer capacity;
    @Column(name = "qr_code", nullable = false, length = 100)
    private String qrCode;
    @Column(nullable = false)
    private Boolean available;
    @Column(name = "service_status", nullable = false, length = 20)
    private String serviceStatus;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist void onCreate() {
        LocalDateTime now = VietnamTime.now();
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
        if (available == null) available = true;
        if (serviceStatus == null) serviceStatus = Boolean.TRUE.equals(available) ? "AVAILABLE" : "INACTIVE";
        if (qrCode == null) qrCode = "MM:TABLE:" + java.util.UUID.randomUUID().toString().replace("-", "").toUpperCase(java.util.Locale.ROOT);
    }
    @PreUpdate void onUpdate() { updatedAt = VietnamTime.now(); }
}
