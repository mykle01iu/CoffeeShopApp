package com.coffeeshop.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BeanAdjustmentRequest(@NotNull Long amount, @NotBlank @Size(max = 500) String reason) { }
