package com.coffeeshop.backend.dto;

public record TokenResponse(String token, String refreshToken, String name, String email, String role) {}
