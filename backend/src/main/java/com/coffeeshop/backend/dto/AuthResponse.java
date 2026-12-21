package com.coffeeshop.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AuthResponse {

    private String token;
    private String name;
    private String email;
    private String role;
    private String refreshToken;

    public AuthResponse(String token, String name, String email, String role) {
        this(token, name, email, role, null);
    }
}