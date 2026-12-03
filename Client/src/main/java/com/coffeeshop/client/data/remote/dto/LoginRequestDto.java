package com.coffeeshop.client.data.remote.dto;

/** Body của POST /api/auth/login. */
public final class LoginRequestDto {
    public final String email;
    public final String password;

    public LoginRequestDto(String email, String password) {
        this.email = email;
        this.password = password;
    }
}
