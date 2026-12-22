package com.coffeeshop.backend.service;

public interface EmailSender {
    void sendPasswordResetOtp(String email, String otp);
    void sendEmailChangeOtp(String email, String otp);
}
