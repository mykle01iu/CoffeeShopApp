package com.coffeeshop.backend.dto;

import com.coffeeshop.backend.entity.VoucherType;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record VoucherResponse(Long id, String code, String title, String description, String imageUrl,
        VoucherType type, BigDecimal value, BigDecimal maxDiscount, BigDecimal minOrder,
        LocalDateTime startAt, LocalDateTime endAt, Integer usageLimit, Integer usageLimitPerUser,
        Long beanCost, String tierRequired, Boolean firstOrderOnly, Long freeProductId,
        Boolean available, LocalDateTime createdAt, LocalDateTime updatedAt) { }
