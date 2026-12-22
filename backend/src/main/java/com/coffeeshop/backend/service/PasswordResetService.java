package com.coffeeshop.backend.service;

import com.coffeeshop.backend.dto.ResetPasswordRequest;
import com.coffeeshop.backend.entity.OtpCode;
import com.coffeeshop.backend.entity.User;
import com.coffeeshop.backend.repository.OtpCodeRepository;
import com.coffeeshop.backend.repository.UserRepository;
import com.coffeeshop.backend.util.VietnamPhoneNumber;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;

@Service
public class PasswordResetService {
    private final UserRepository users;
    private final OtpCodeRepository otpCodes;
    private final PasswordEncoder passwordEncoder;
    private final EmailSender emailSender;
    private final SecurityTokenService securityTokens;
    private final SecurityAuditService audit;
    private final OtpAttemptService otpAttempts;
    private final SecureRandom random = new SecureRandom();

    @Value("${mocmien.security.otp-hmac-key:}")
    private String otpHmacKey;
    @Value("${mocmien.security.otp-expiration-minutes:5}")
    private int otpExpirationMinutes;
    @Value("${mocmien.security.otp-resend-cooldown-seconds:60}")
    private int otpResendCooldownSeconds;

    public PasswordResetService(UserRepository users, OtpCodeRepository otpCodes,
                                PasswordEncoder passwordEncoder, EmailSender emailSender,
                                SecurityTokenService securityTokens, SecurityAuditService audit,
                                OtpAttemptService otpAttempts) {
        this.users = users;
        this.otpCodes = otpCodes;
        this.passwordEncoder = passwordEncoder;
        this.emailSender = emailSender;
        this.securityTokens = securityTokens;
        this.audit = audit;
        this.otpAttempts = otpAttempts;
    }

    @Transactional
    public void request(String identifier) {
        User user = findForReset(identifier);
        if (user == null || !Boolean.TRUE.equals(user.getEnabled())) return;
        LocalDateTime now = LocalDateTime.now();
        otpCodes.findTopByUser_IdAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(user.getId(), "PASSWORD_RESET")
                .ifPresent(latest -> {
                    if (latest.getCreatedAt().isAfter(now.minusSeconds(otpResendCooldownSeconds))) {
                        throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                                "Please wait before requesting another OTP");
                    }
                });
        String otp = String.format("%06d", random.nextInt(1_000_000));
        OtpCode code = new OtpCode();
        code.setUser(user);
        code.setPurpose("PASSWORD_RESET");
        code.setOtpHash(hmac(otp));
        code.setCreatedAt(now);
        code.setExpiresAt(now.plusMinutes(otpExpirationMinutes));
        code.setAttemptCount(0);
        otpCodes.save(code);
        emailSender.sendPasswordResetOtp(user.getEmail(), otp);
    }

    @Transactional
    public void reset(ResetPasswordRequest request) {
        User user = findForReset(request.identifier());
        if (user == null || !Boolean.TRUE.equals(user.getEnabled()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired OTP");
        OtpCode code = otpCodes.findTopByUser_IdAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(user.getId(), "PASSWORD_RESET")
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired OTP"));
        if (code.getExpiresAt().isBefore(LocalDateTime.now()) || code.getUsedAt() != null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired OTP");
        if (code.getAttemptCount() >= 5)
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many OTP attempts");
        if (!hmac(request.otp()).equals(code.getOtpHash())) {
            otpAttempts.incrementFailedAttempt(code.getId());
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired OTP");
        }
        if (otpCodes.claimForUse(code.getId(), LocalDateTime.now(), LocalDateTime.now()) != 1)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired OTP");
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        user.setPasswordChangedAt(LocalDateTime.now());
        user.setSecurityVersion((user.getSecurityVersion() == null ? 0 : user.getSecurityVersion()) + 1);
        users.saveAndFlush(user);
        securityTokens.revokeUserSessions(user.getId());
        audit.record(user.getId(), "PASSWORD_RESET", "Password reset completed");
    }

    private User findForReset(String identifier) {
        if (identifier == null) return null;
        if (identifier.contains("@")) return users.findByEmail(identifier.trim().toLowerCase(java.util.Locale.ROOT)).orElse(null);
        try {
            return users.findByPhone(VietnamPhoneNumber.normalize(identifier)).orElse(null);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private String hmac(String value) {
        if (otpHmacKey == null || otpHmacKey.isBlank())
            throw new IllegalStateException("mocmien.security.otp-hmac-key is required");
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(otpHmacKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("OTP HMAC unavailable", ex);
        }
    }
}
