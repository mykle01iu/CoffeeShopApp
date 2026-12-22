package com.coffeeshop.client.data.remote.dto;

/** Body của POST /api/auth/register (bổ sung trường phone tuỳ chọn). */
public final class RegisterRequestDto {
    public final String name;
    public final String email;
    public final String phone;
    public final String password;

    public RegisterRequestDto(String name, String email, String password) {
        this(name, email, null, password);
    }

    public RegisterRequestDto(String name, String email, String phone, String password) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.password = password;
    }
}
