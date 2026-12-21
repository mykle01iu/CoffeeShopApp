package com.coffeeshop.backend.repository;

import com.coffeeshop.backend.entity.VoucherUsage;
import com.coffeeshop.backend.entity.VoucherUsageStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface VoucherUsageRepository extends JpaRepository<VoucherUsage,Long> {
    long countByStatus(VoucherUsageStatus status);
    long countByUserVoucher_Voucher_IdAndStatus(Long voucherId,VoucherUsageStatus status);
    long countByUserVoucher_Voucher_IdAndUserVoucher_User_IdAndStatus(Long voucherId,Long userId,VoucherUsageStatus status);
    List<VoucherUsage> findByUserVoucher_Voucher_IdOrderByUsedAtDesc(Long voucherId);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select u from VoucherUsage u where u.userVoucher.id=:uvId and u.order.id=:orderId and u.status=:status") Optional<VoucherUsage> findUsedForUpdate(@Param("uvId") Long userVoucherId,@Param("orderId") Long orderId,@Param("status") VoucherUsageStatus status);
}
