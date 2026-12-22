package com.coffeeshop.backend.dto;

import jakarta.validation.constraints.*;

public record CafeTableRequest(@NotNull @Positive Long storeId,
                               @NotBlank @Size(max = 30) String tableNumber,
                               @Size(max = 100) String tableName,
                               @NotNull @Min(1) @Max(50) Integer capacity,
                               Boolean available) { }
