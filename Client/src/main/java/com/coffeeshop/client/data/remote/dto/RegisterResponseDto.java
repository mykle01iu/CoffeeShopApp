package com.coffeeshop.client.data.remote.dto;

/** Phản hồi của POST /api/auth/register: id, name, email, role (không có token). */
public final class RegisterResponseDto {
    public Long id;
    public String name;
    public String email;
    public String role;
}
