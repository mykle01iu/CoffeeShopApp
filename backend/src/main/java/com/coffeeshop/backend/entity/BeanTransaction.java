package com.coffeeshop.backend.entity;

import com.coffeeshop.backend.util.VietnamTime;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "bean_transactions", uniqueConstraints = @UniqueConstraint(name = "uk_bean_transactions_user_key", columnNames = {"user_id", "idempotency_key"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class BeanTransaction {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private Order order;
    @Column(nullable = false)
    private Long amount;
    @Column(name = "balance_after", nullable = false)
    private Long balanceAfter;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BeanTransactionType type;
    @Column(name = "reference_id", length = 100)
    private String referenceId;
    @Column(length = 500)
    private String note;
    @Column(name = "performed_by", nullable = false, length = 150)
    private String performedBy;
    @Column(name = "idempotency_key", nullable = false, length = 140)
    private String idempotencyKey;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    @PrePersist void beforeInsert() { if (createdAt == null) createdAt = VietnamTime.now(); }
}
