package com.coffeeshop.backend.entity;

import com.coffeeshop.backend.util.VietnamTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity @Table(name="voucher_audit_logs") @Getter @Setter @NoArgsConstructor
public class VoucherAuditLog {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="voucher_id", nullable=false) private Voucher voucher;
    @Column(nullable=false, length=30) private String action;
    @Column(name="actor", nullable=false, length=150) private String actor;
    @Column(name="detail", length=1000) private String detail;
    @Column(name="created_at", nullable=false) private LocalDateTime createdAt;
    public VoucherAuditLog(Voucher voucher,String action,String actor,String detail){this.voucher=voucher;this.action=action;this.actor=actor;this.detail=detail;this.createdAt=VietnamTime.now();}
}
