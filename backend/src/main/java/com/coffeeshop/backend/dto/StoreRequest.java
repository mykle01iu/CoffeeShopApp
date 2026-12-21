package com.coffeeshop.backend.dto;

import jakarta.validation.constraints.*;
import java.time.LocalTime;

public record StoreRequest(@NotBlank @Size(max = 30) String code,
                           @NotBlank @Size(max = 120) String name,
                           @NotBlank @Size(max = 500) String address,
                           @Pattern(regexp = "^$|^(0\\d{9}|\\+84\\d{9})$") String phone,
                           LocalTime openingTime, LocalTime closingTime,
                           Boolean isOpen, Boolean available) { }
