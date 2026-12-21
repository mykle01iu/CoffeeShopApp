package com.coffeeshop.backend.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
public class DisabledEmailSender implements EmailSender {
    @Override
    public void sendPasswordResetOtp(String email, String otp) {
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Email delivery is unavailable");
    }

    @Override
    public void sendEmailChangeOtp(String email, String otp) {
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Email delivery is unavailable");
    }
}
