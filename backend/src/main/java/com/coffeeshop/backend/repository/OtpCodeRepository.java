package com.coffeeshop.backend.repository;

import com.coffeeshop.backend.entity.OtpCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OtpCodeRepository extends JpaRepository<OtpCode, Long> {
    Optional<OtpCode> findTopByUser_IdAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(Long userId, String purpose);
    void deleteByUser_Id(Long userId);
}
