package com.coffeeshop.client.data;

/** Kho gửi và xác thực mã OTP cho Đăng ký và Quên mật khẩu. */
public interface OtpRepository {
    interface Callback {
        void onSuccess();
        void onError(String message);
    }

    void sendResetOtp(String identifier, Callback callback);

    void resetPassword(String identifier, String otp, String newPassword, Callback callback);

    void sendRegisterOtp(String email, Callback callback);
}
