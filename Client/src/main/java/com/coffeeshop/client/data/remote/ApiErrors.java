package com.coffeeshop.client.data.remote;

import com.coffeeshop.client.data.remote.dto.ApiErrorDto;
import com.google.gson.Gson;

import java.io.IOException;
import java.net.SocketTimeoutException;

import okhttp3.ResponseBody;
import retrofit2.Response;

/** Chuyển lỗi HTTP / lỗi mạng thành câu thông báo tiếng Việt cho người dùng. */
public final class ApiErrors {
    private ApiErrors() { }

    /** Lỗi khi server có trả lời nhưng mã HTTP không phải 2xx. */
    public static String fromResponse(Response<?> response, String fallback) {
        String serverMessage = readMessage(response);
        if (serverMessage != null) return serverMessage;
        switch (response.code()) {
            case 401: return "Phiên đăng nhập không hợp lệ. Vui lòng đăng nhập lại.";
            case 403: return "Bạn không có quyền thực hiện thao tác này.";
            case 404: return "Không tìm thấy dữ liệu yêu cầu.";
            default:
                if (response.code() >= 500) return "Máy chủ đang gặp sự cố. Vui lòng thử lại sau.";
                return fallback;
        }
    }

    /** Lỗi khi không gọi được tới server (mất mạng, sai địa chỉ, backend chưa chạy...). */
    public static String fromFailure(Throwable throwable) {
        if (throwable instanceof SocketTimeoutException) {
            return "Máy chủ phản hồi quá lâu. Vui lòng thử lại.";
        }
        if (throwable instanceof IOException) {
            return "Không kết nối được máy chủ. Kiểm tra mạng hoặc backend đã chạy chưa.";
        }
        return "Đã có lỗi xảy ra. Vui lòng thử lại.";
    }

    private static String readMessage(Response<?> response) {
        ResponseBody body = response.errorBody();
        if (body == null) return null;
        try {
            String raw = body.string();
            if (raw == null || raw.trim().isEmpty()) return null;
            ApiErrorDto error = new Gson().fromJson(raw, ApiErrorDto.class);
            if (error != null && error.message != null && !error.message.trim().isEmpty()) {
                return error.message.trim();
            }
        } catch (Exception ignored) {
            // Body không phải JSON (ví dụ trang lỗi của Spring Security) -> dùng thông báo theo mã HTTP.
        }
        return null;
    }
}
