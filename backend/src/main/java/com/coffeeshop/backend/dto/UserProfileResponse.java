package com.coffeeshop.backend.dto;

import java.time.LocalDateTime;
import java.time.LocalDate;

public record UserProfileResponse(
        Long id,
        String name,
        String email,
        String phone,
        String role,
        LocalDateTime createdAt,
        LocalDate birthday,
        String gender,
        String avatarUrl,
        String memberCode,
        String tier,
        java.time.LocalDateTime tierSince,
        Long beanBalance,
        Long tierQualifyingBeans
) {
}

