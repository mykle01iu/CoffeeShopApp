package com.coffeeshop.client.data.remote.dto;

public final class UpdateProfileRequestDto {
    public String name;
    public String phone;

    public UpdateProfileRequestDto(String name) {
        this(name, null);
    }

    public UpdateProfileRequestDto(String name, String phone) {
        this.name = name;
        this.phone = phone;
    }
}
