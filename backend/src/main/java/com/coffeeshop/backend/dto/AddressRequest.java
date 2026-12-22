package com.coffeeshop.backend.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record AddressRequest(
        @NotBlank @Size(max = 30) String label,
        @Size(max = 100) String customLabel,
        @NotBlank @Size(max = 100) String receiverName,
        @NotBlank @Size(max = 30) String receiverPhone,
        @NotBlank @Size(max = 255) String street,
        @NotBlank @Size(max = 100) String ward,
        @NotBlank @Size(max = 100) String district,
        @NotBlank @Size(max = 100) String province,
        @Size(max = 2000) String detail,
        @DecimalMin("-90.0") @DecimalMax("90.0") BigDecimal latitude,
        @DecimalMin("-180.0") @DecimalMax("180.0") BigDecimal longitude,
        Boolean isDefault
) { }
