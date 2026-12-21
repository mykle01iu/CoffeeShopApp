package com.coffeeshop.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RefundRequest(
        @NotBlank @Size(max=500) String reason,
        @Size(max=100) String refundReference,
        @NotBlank @Size(max=100) String idempotencyKey
) {}
