package com.coffeeshop.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public record VoucherClaimRequest(@NotBlank @Size(max=40) String code) { }
