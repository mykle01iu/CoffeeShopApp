package com.coffeeshop.client.data.remote.dto;

/** Body của POST /api/auth/login (gửi cả identifier và email để tương thích cả backend mới và cũ). */
public final class LoginRequestDto {
    public final String identifier;
    public final String email;
    public final String password;

    public LoginRequestDto(String identifier, String password) {
        this.identifier = identifier;
        this.email = identifier;
        this.password = password;
    }
}
