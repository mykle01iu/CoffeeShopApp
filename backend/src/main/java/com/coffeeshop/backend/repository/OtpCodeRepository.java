package com.coffeeshop.backend.repository;

import com.coffeeshop.backend.entity.OtpCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface OtpCodeRepository extends JpaRepository<OtpCode, Long> {
    Optional<OtpCode> findTopByUser_IdAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(Long userId, String purpose);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update OtpCode o set o.attemptCount = o.attemptCount + 1 " +
            "where o.id = :id and o.usedAt is null and o.attemptCount < 5")
    int incrementAttemptCount(@Param("id") Long id);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update OtpCode o set o.usedAt = :usedAt " +
            "where o.user.id = :userId and o.purpose = :purpose and o.usedAt is null")
    int invalidateUnusedForPurpose(@Param("userId") Long userId,
                                   @Param("purpose") String purpose,
                                   @Param("usedAt") LocalDateTime usedAt);

    java.util.List<OtpCode> findAllByUser_IdAndPurposeAndUsedAtIsNull(Long userId, String purpose);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update OtpCode o set o.usedAt = :usedAt where o.id = :id and o.usedAt is null " +
            "and o.expiresAt > :now and o.attemptCount < 5")
    int claimForUse(@Param("id") Long id, @Param("usedAt") LocalDateTime usedAt,
                    @Param("now") LocalDateTime now);

    void deleteByUser_Id(Long userId);
}
