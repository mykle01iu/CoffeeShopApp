package com.coffeeshop.client.data.remote;

import com.coffeeshop.client.data.remote.dto.ApiErrorDto;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.concurrent.CancellationException;

import okhttp3.ResponseBody;
import retrofit2.Response;

public final class ApiErrors {
    private static final String DEFAULT_FALLBACK = "Đã có lỗi xảy ra. Vui lòng thử lại.";
    private ApiErrors() { }

    public static String translate(String backendMessage) {
        return ErrorMessages.translate(backendMessage, DEFAULT_FALLBACK);
    }

    public static String translate(String backendMessage, String fallback) {
        return ErrorMessages.translate(backendMessage, fallback == null ? DEFAULT_FALLBACK : fallback);
    }

    public static String fromResponse(Response<?> response, String fallback) {
        if (response == null) return fallbackOrDefault(fallback);
        String defaultMessage = fallbackOrDefault(fallback);
        String bodyMessage = readMessage(response);
        if (hasUsefulMessage(bodyMessage)) return translate(bodyMessage, defaultMessage);
        switch (response.code()) {
            case 401: return "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại.";
            case 403: return "Bạn không có quyền thực hiện thao tác này.";
            case 404: return "Không tìm thấy dữ liệu.";
            case 409: return "Dữ liệu đã thay đổi, vui lòng tải lại.";
            case 429: return "Thao tác quá nhanh, vui lòng thử lại sau.";
            default: return response.code() >= 500 ? "Hệ thống đang gặp sự cố. Vui lòng thử lại sau." : defaultMessage;
        }
    }

    public static String fromFailure(Throwable throwable) {
        if (throwable == null) return DEFAULT_FALLBACK;
        if (throwable instanceof CancellationException || isCancelled(throwable)) return null;
        if (throwable instanceof SocketTimeoutException) return "Máy chủ phản hồi quá lâu. Vui lòng thử lại.";
        if (throwable instanceof UnknownHostException || throwable instanceof ConnectException) return "Không kết nối được máy chủ. Kiểm tra mạng hoặc thử lại sau.";
        if (throwable instanceof JsonSyntaxException || throwable instanceof IllegalStateException) return "Dữ liệu từ máy chủ không hợp lệ.";
        if (throwable instanceof IOException) return "Không kết nối được máy chủ. Kiểm tra mạng hoặc thử lại sau.";
        return DEFAULT_FALLBACK;
    }

    private static boolean isCancelled(Throwable throwable) {
        String message = throwable.getMessage();
        return message != null && (message.equalsIgnoreCase("Canceled") || message.equalsIgnoreCase("Cancelled"));
    }

    private static String fallbackOrDefault(String fallback) { return fallback == null || fallback.trim().isEmpty() ? DEFAULT_FALLBACK : fallback; }
    private static boolean hasUsefulMessage(String value) { return value != null && !value.trim().isEmpty(); }

    private static String readMessage(Response<?> response) {
        ResponseBody body = response.errorBody();
        if (body == null) return null;
        try {
            String raw = body.string();
            if (raw == null || raw.trim().isEmpty()) return null;
            ApiErrorDto error = new Gson().fromJson(raw, ApiErrorDto.class);
            return error == null || error.message == null || error.message.trim().isEmpty() ? null : error.message.trim();
        } catch (Exception ignored) {
            return null;
        }
    }
}
