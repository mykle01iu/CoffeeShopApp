package com.coffeeshop.client.ui.auth;

import androidx.lifecycle.ViewModel;

/** Giữ mã OTP đang nhập và mốc thời gian đếm ngược 60s khi xoay màn hình. */
public class OtpViewModel extends ViewModel {
    private String otpCode = "";
    private long countdownEndMs = 0L;

    public String getOtpCode() {
        return otpCode;
    }

    public void setOtpCode(String code) {
        this.otpCode = code == null ? "" : code;
    }

    public long getCountdownEndMs() {
        return countdownEndMs;
    }

    public void resetCountdown(long nowMs) {
        this.countdownEndMs = nowMs + 60_000L;
    }

    public long remainingMs(long nowMs) {
        if (countdownEndMs <= 0L) return 60_000L;
        return Math.max(0L, countdownEndMs - nowMs);
    }

    public static String maskEmail(String identifier) {
        if (identifier == null) return "";
        String s = identifier.trim();
        int at = s.indexOf('@');
        if (at >= 1) {
            return s.charAt(0) + "\u2022\u2022\u2022\u2022\u2022" + s.substring(at);
        }
        if (s.length() >= 4) {
            return s.substring(0, 3) + "\u2022\u2022\u2022\u2022" + s.substring(s.length() - 2);
        }
        return s;
    }
}
