package com.coffeeshop.backend.dto;

import com.coffeeshop.backend.entity.VoucherType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record VoucherRequest(
        @NotBlank @Size(max=40) String code,
        @NotBlank @Size(max=150) String title,
        @Size(max=1000) String description,
        @Size(max=1000) String imageUrl,
        @NotNull VoucherType type,
        @DecimalMin("0.00") BigDecimal value,
        @DecimalMin("0.00") BigDecimal maxDiscount,
        @NotNull @DecimalMin("0.00") BigDecimal minOrder,
        @NotNull LocalDateTime startAt,
        @NotNull LocalDateTime endAt,
        @Positive Integer usageLimit,
        @Positive Integer usageLimitPerUser,
        @NotNull @Min(0) Long beanCost,
        @Size(max=30) String tierRequired,
        @NotNull Boolean firstOrderOnly,
        @Positive Long freeProductId,
        @NotNull Boolean available) { }
