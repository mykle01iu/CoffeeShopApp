package com.coffeeshop.backend.repository;

import com.coffeeshop.backend.entity.UserVoucher;
import com.coffeeshop.backend.entity.UserVoucherStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface UserVoucherRepository extends JpaRepository<UserVoucher,Long> {
    @EntityGraph(attributePaths={"voucher","voucher.freeProduct","usedOrder"}) Page<UserVoucher> findByUser_IdOrderByClaimedAtDesc(Long userId,Pageable pageable);
    @EntityGraph(attributePaths={"voucher","voucher.freeProduct","usedOrder"}) Page<UserVoucher> findByUser_IdAndStatusOrderByClaimedAtDesc(Long userId,UserVoucherStatus status,Pageable pageable);
    @EntityGraph(attributePaths={"voucher","voucher.freeProduct","usedOrder"}) Optional<UserVoucher> findByIdAndUser_Id(Long id,Long userId);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select uv from UserVoucher uv join fetch uv.voucher v left join fetch v.freeProduct where uv.id=:id and uv.user.id=:userId") Optional<UserVoucher> findByIdAndUser_IdForUpdate(@Param("id") Long id,@Param("userId") Long userId);
    Optional<UserVoucher> findByUser_IdAndVoucher_Id(Long userId,Long voucherId);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select uv from UserVoucher uv join fetch uv.voucher where uv.user.id=:userId and uv.voucher.id=:voucherId") Optional<UserVoucher> findByUser_IdAndVoucher_IdForUpdate(@Param("userId") Long userId,@Param("voucherId") Long voucherId);
    boolean existsByUser_IdAndVoucher_Id(Long userId,Long voucherId);
    boolean existsByVoucher_Id(Long voucherId);
    long countByVoucher_IdAndStatus(Long voucherId,UserVoucherStatus status);
    long countByVoucher_IdAndUser_IdAndStatus(Long voucherId,Long userId,UserVoucherStatus status);
    List<UserVoucher> findByVoucher_IdOrderByClaimedAtDesc(Long voucherId);
    Optional<UserVoucher> findByUsedOrder_Id(Long orderId);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select uv from UserVoucher uv join fetch uv.voucher where uv.usedOrder.id=:orderId") Optional<UserVoucher> findByUsedOrder_IdForUpdate(@Param("orderId") Long orderId);
    @Modifying @Query("update UserVoucher uv set uv.status=:expired where uv.status=:available and uv.expiresAt is not null and uv.expiresAt < :now") int expireAvailable(@Param("available") UserVoucherStatus available,@Param("expired") UserVoucherStatus expired,@Param("now") LocalDateTime now);
}
