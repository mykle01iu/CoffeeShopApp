package com.coffeeshop.backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
public class MockEmailSender implements EmailSender {
    private static final Logger logger = LoggerFactory.getLogger(MockEmailSender.class);
    private volatile String lastPasswordResetOtp;
    private volatile String lastEmailChangeOtp;

    @Override
    public void sendPasswordResetOtp(String email, String otp) {
        lastPasswordResetOtp = otp;
        logger.warn("Mock email sender enabled; password-reset OTP was not sent over SMTP");
    }

    @Override
    public void sendEmailChangeOtp(String email, String otp) {
        lastEmailChangeOtp = otp;
        logger.warn("Mock email sender enabled; email-change OTP was not sent over SMTP");
    }

    public String consumePasswordResetOtp() { String value = lastPasswordResetOtp; lastPasswordResetOtp = null; return value; }
    public String consumeEmailChangeOtp() { String value = lastEmailChangeOtp; lastEmailChangeOtp = null; return value; }
}
