package com.coffeeshop.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;

import java.time.LocalDate;

public record UpdateProfileRequest(

        @NotBlank(message = "Ten khong duoc de trong")
        @Size(
                max = 100,
                message = "Ten khong duoc vuot qua 100 ky tu"
        )
        String name,

        @jakarta.validation.constraints.Pattern(regexp = "^$|^(0\\d{9}|\\+84\\d{9})$",
                message = "So dien thoai Viet Nam khong hop le")
        String phone,

        @Past(message = "Birthday must be in the past")
        LocalDate birthday,

        @Size(max = 30, message = "Gender must be at most 30 characters")
        String gender,

        @Size(max = 500, message = "Avatar URL must be at most 500 characters")
        String avatarUrl

) {
    public UpdateProfileRequest(String name, String phone) {
        this(name, phone, null, null, null);
    }
}
