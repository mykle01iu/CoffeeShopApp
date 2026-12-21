package com.coffeeshop.backend.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "mocmien.email.enabled", havingValue = "true")
public class SmtpEmailSender implements EmailSender {
    private final JavaMailSender mailSender;

    public SmtpEmailSender(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public void sendPasswordResetOtp(String email, String otp) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(email);
        message.setSubject("Moc Mien password reset OTP");
        message.setText("Your password reset OTP is " + otp + ". It expires in 5 minutes.");
        mailSender.send(message);
    }

    @Override
    public void sendEmailChangeOtp(String email, String otp) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(email);
        message.setSubject("Moc Mien email change OTP");
        message.setText("Your email change OTP is " + otp + ". It expires in 5 minutes.");
        mailSender.send(message);
    }
}
