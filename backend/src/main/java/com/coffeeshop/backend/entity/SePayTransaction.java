package com.coffeeshop.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

/** Provider receipt journal; payment state remains on orders. */
@Entity
@Table(name = "sepay_transactions")
@Getter @Setter
public class SePayTransaction {
    @Id private Long id;
    @Column(name = "order_id") private Long orderId;
    @Column(nullable = false, length = 40) private String outcome;
    @Column(nullable = false, columnDefinition = "TEXT") private String payload;
    @Column(name = "received_at", nullable = false) private LocalDateTime receivedAt;
}
