package com.coffeeshop.backend.dto;

import jakarta.validation.constraints.Size;

public record ConfirmPaymentRequest(
        @Size(max = 100) String reference,
        @Size(max = 500) String note
) {}
