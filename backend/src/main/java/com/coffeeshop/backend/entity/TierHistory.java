package com.coffeeshop.backend.entity;

import com.coffeeshop.backend.util.VietnamTime;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "tier_history")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TierHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    @Column(name = "from_tier", length = 30)
    private String fromTier;
    @Column(name = "to_tier", nullable = false, length = 30)
    private String toTier;
    @Column(nullable = false, length = 150)
    private String reason;
    @Column(name = "changed_at", nullable = false)
    private LocalDateTime changedAt;
    @PrePersist void beforeInsert() { if (changedAt == null) changedAt = VietnamTime.now(); }
}
