package com.coffeeshop.client.data.remote.dto;

/** Body của POST /api/auth/login (email hoặc số điện thoại trong identifier). */
public final class LoginRequestDto {
    public final String identifier;
    public final String password;

    public LoginRequestDto(String identifier, String password) {
        this.identifier = identifier;
        this.password = password;
    }
}
