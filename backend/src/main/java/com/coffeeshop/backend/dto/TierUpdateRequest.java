package com.coffeeshop.backend.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record TierUpdateRequest(@NotBlank @Size(max = 100) String name,
                                @NotNull @Min(0) Long minBeans,
                                @NotNull @Min(0) Long keepBeans,
                                @NotNull @DecimalMin("0.0001") @DecimalMax("100.0000") BigDecimal earnMultiplier,
                                @NotNull @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal discountPercent,
                                @NotNull @Min(0) @Max(1000) Integer freeShipPerMonth,
                                @Size(max = 500) String description,
                                @NotNull Boolean available) { }
