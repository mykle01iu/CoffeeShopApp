package com.coffeeshop.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
public record AdminVoucherGiftRequest(@NotBlank @Size(max=14) String memberCode, @NotNull Long voucherId) { }
