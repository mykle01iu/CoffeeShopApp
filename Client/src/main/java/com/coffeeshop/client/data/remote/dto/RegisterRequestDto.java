package com.coffeeshop.client.data.remote.dto;

/** Body của POST /api/auth/register. */
public final class RegisterRequestDto {
    public final String name;
    public final String email;
    public final String phone;
    public final String password;
    public final String birthday;
    public final String gender;

    public RegisterRequestDto(String name, String email, String password) {
        this(name, email, null, password, null, null);
    }

    public RegisterRequestDto(String name, String email, String phone, String password) {
        this(name, email, phone, password, null, null);
    }

    public RegisterRequestDto(String name, String email, String phone, String password,
                              String birthday, String gender) {
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.password = password;
        this.birthday = birthday;
        this.gender = gender;
    }
}
