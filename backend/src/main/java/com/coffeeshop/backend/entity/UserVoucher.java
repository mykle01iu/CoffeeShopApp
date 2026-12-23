package com.coffeeshop.backend.entity;

import com.coffeeshop.backend.util.VietnamTime;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Table(name = "user_vouchers", uniqueConstraints = @UniqueConstraint(name = "uk_user_vouchers_owner_voucher", columnNames = {"user_id", "voucher_id"}))
@Getter @Setter @NoArgsConstructor
public class UserVoucher {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id", nullable = false) private User user;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "voucher_id", nullable = false) private Voucher voucher;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private UserVoucherStatus status = UserVoucherStatus.AVAILABLE;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private VoucherSource source;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "used_order_id") private Order usedOrder;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "granted_by_user_id") private User grantedByUser;
    @Column(name = "claimed_at", nullable = false) private LocalDateTime claimedAt;
    @Column(name = "used_at") private LocalDateTime usedAt;
    @Column(name = "expires_at") private LocalDateTime expiresAt;
    @Column(name = "granted_by", length = 150) private String grantedBy;
    @Column(name="redeem_idempotency_key",length=140,unique=true) private String redeemIdempotencyKey;
    @PrePersist void beforeInsert() { if(claimedAt==null) claimedAt=VietnamTime.now(); }
}
