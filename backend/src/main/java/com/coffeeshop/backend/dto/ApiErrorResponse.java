package com.coffeeshop.backend.dto;

import com.coffeeshop.backend.util.VietnamTime;

import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;

public record ApiErrorResponse(
        String timestamp,
        int status,
        String error,
        String message,
        String path) {

    public static ApiErrorResponse of(HttpStatus status, String message, String path) {
        return of(status.value(), status.getReasonPhrase(), message, path);
    }

    public static ApiErrorResponse of(int status, String error,
                                      String message, String path) {
        return new ApiErrorResponse(
                VietnamTime.now().toString(),
                status,
                error,
                message,
                path);
    }
}
