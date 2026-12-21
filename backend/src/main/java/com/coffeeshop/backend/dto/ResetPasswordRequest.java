package com.coffeeshop.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(@NotBlank String identifier, @NotBlank @Size(min=6,max=6) String otp,
                                   @NotBlank @Size(min=8,max=100) String newPassword) {}
