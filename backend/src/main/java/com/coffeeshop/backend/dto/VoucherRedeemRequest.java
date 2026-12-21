package com.coffeeshop.backend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
public record VoucherRedeemRequest(@NotNull @Positive Long voucherId) { }
