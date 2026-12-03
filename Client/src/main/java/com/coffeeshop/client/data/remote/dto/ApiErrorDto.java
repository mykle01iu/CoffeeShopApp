package com.coffeeshop.client.data.remote.dto;

/** Cấu trúc lỗi do GlobalExceptionHandler của backend trả về. */
public final class ApiErrorDto {
    public Integer status;
    public String error;
    public String message;
    public String path;
}
