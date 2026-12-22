package com.coffeeshop.client.data.remote.dto;

public final class UpdateProfileRequestDto {
    public String name;
    public String phone;
    public String birthday;
    public String gender;
    public String avatarUrl;

    public UpdateProfileRequestDto(String name) {
        this(name, null);
    }

    public UpdateProfileRequestDto(String name, String phone) {
        this.name = name;
        this.phone = phone;
    }

    public UpdateProfileRequestDto(String name, String phone, String birthday,
                                   String gender, String avatarUrl) {
        this.name = name;
        this.phone = phone;
        this.birthday = birthday;
        this.gender = gender;
        this.avatarUrl = avatarUrl;
    }
}
