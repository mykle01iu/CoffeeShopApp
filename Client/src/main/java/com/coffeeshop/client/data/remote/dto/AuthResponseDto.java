package com.coffeeshop.client.data.remote.dto;

/** Phản hồi của POST /api/auth/login: token, name, email, role. */
public final class AuthResponseDto {
    public String token;
    public String name;
    public String email;
    public String role;
}
