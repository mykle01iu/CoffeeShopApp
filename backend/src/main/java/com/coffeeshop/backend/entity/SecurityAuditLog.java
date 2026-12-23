package com.coffeeshop.backend.entity;

import com.coffeeshop.backend.util.VietnamTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "security_audit_logs")
@Getter
@Setter
@NoArgsConstructor
public class SecurityAuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name="user_id")
    private Long userId;

    @Column(nullable=false,length=50)
    private String event;

    @Column(length=500)
    private String detail;

    @Column(name="created_at",nullable=false)
    private LocalDateTime createdAt = VietnamTime.now();

    public SecurityAuditLog(Long userId, String event, String detail) {
        this.userId = userId;
        this.event = event;
        this.detail = detail;
    }
}
