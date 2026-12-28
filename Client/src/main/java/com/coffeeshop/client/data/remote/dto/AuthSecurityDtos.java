package com.coffeeshop.client.data.remote.dto;

/** DTO cho quên mật khẩu và đặt lại mật khẩu. */
public final class AuthSecurityDtos {
    private AuthSecurityDtos() { }

    public static final class ForgotPasswordRequestDto {
        public final String identifier;

        public ForgotPasswordRequestDto(String identifier) {
            this.identifier = identifier;
        }
    }

    public static final class ResetPasswordRequestDto {
        public final String identifier;
        public final String otp;
        public final String newPassword;

        public ResetPasswordRequestDto(String identifier, String otp, String newPassword) {
            this.identifier = identifier;
            this.otp = otp;
            this.newPassword = newPassword;
        }
    }

    public static final class ChangePasswordRequestDto {
        public final String currentPassword;
        public final String newPassword;

        public ChangePasswordRequestDto(String currentPassword, String newPassword) {
            this.currentPassword = currentPassword;
            this.newPassword = newPassword;
        }
    }
}
