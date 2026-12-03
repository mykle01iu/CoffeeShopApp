package com.coffeeshop.client.data.remote.dto;

/** Body của POST /api/auth/register. */
public final class RegisterRequestDto {
    public final String name;
    public final String email;
    public final String password;

    public RegisterRequestDto(String name, String email, String password) {
        this.name = name;
        this.email = email;
        this.password = password;
    }
}
