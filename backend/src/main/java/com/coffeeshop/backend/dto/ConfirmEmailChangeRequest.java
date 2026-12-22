package com.coffeeshop.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConfirmEmailChangeRequest(@NotBlank @Email @Size(max=254) String newEmail,
                                        @NotBlank @Size(min=6,max=6) String otp) {}
