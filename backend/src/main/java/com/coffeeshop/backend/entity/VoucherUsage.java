package com.coffeeshop.backend.entity;

import com.coffeeshop.backend.util.VietnamTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity @Table(name="voucher_usages") @Getter @Setter @NoArgsConstructor
public class VoucherUsage {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="user_voucher_id",nullable=false) private UserVoucher userVoucher;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="order_id",nullable=false) private Order order;
    @Column(name="discount_amount",nullable=false,precision=15,scale=2) private BigDecimal discountAmount;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private VoucherUsageStatus status=VoucherUsageStatus.USED;
    @Column(name="used_at",nullable=false) private LocalDateTime usedAt;
    @Column(name="restored_at") private LocalDateTime restoredAt;
    public VoucherUsage(UserVoucher userVoucher,Order order,BigDecimal discountAmount){this.userVoucher=userVoucher;this.order=order;this.discountAmount=discountAmount;this.usedAt=VietnamTime.now();}
}
