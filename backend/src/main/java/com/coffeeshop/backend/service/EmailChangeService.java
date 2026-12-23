package com.coffeeshop.backend.service;

import com.coffeeshop.backend.util.VietnamTime;

import com.coffeeshop.backend.dto.ConfirmEmailChangeRequest;
import com.coffeeshop.backend.dto.RequestEmailChangeRequest;
import com.coffeeshop.backend.entity.OtpCode;
import com.coffeeshop.backend.entity.User;
import com.coffeeshop.backend.repository.OtpCodeRepository;
import com.coffeeshop.backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class EmailChangeService {
    private final UserRepository users;
    private final OtpCodeRepository otpCodes;
    private final PasswordEncoder passwordEncoder;
    private final EmailSender emailSender;
    private final SecurityTokenService securityTokens;
    private final SecurityAuditService audit;
    private final OtpAttemptService otpAttempts;
    private final TransactionTemplate transactions;
    private final SecureRandom random = new SecureRandom();

    @Value("${mocmien.security.otp-hmac-key:}")
    private String otpHmacKey;
    @Value("${mocmien.security.otp-expiration-minutes:5}")
    private int otpExpirationMinutes;
    @Value("${mocmien.security.otp-resend-cooldown-seconds:60}")
    private int otpResendCooldownSeconds;

    public EmailChangeService(UserRepository users, OtpCodeRepository otpCodes,
                              PasswordEncoder passwordEncoder, EmailSender emailSender,
                              SecurityTokenService securityTokens, SecurityAuditService audit,
                              OtpAttemptService otpAttempts, PlatformTransactionManager transactionManager) {
        this.users = users;
        this.otpCodes = otpCodes;
        this.passwordEncoder = passwordEncoder;
        this.emailSender = emailSender;
        this.securityTokens = securityTokens;
        this.audit = audit;
        this.otpAttempts = otpAttempts;
        this.transactions = new TransactionTemplate(transactionManager);
    }

    @Transactional
    public void request(Authentication authentication, RequestEmailChangeRequest request) {
        if (authentication == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        User user = users.findByEmailForOtpUpdate(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required"));
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
        String email = request.newEmail().trim().toLowerCase(Locale.ROOT);
        if (email.equalsIgnoreCase(user.getEmail()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "New email must differ");
        if (users.existsByEmail(email))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already in use");
        LocalDateTime now = VietnamTime.now();
        String purpose = "EMAIL_CHANGE:" + email;
        otpCodes.findTopByUser_IdAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(user.getId(), purpose)
                .ifPresent(latest -> {
                    if (latest.getCreatedAt().isAfter(now.minusSeconds(otpResendCooldownSeconds))) {
                        throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                                "Please wait before requesting another OTP");
                    }
                });
        java.util.List<OtpCode> unusedCodes =
                otpCodes.findAllByUser_IdAndPurposeAndUsedAtIsNull(user.getId(), purpose);
        for (OtpCode unused : unusedCodes) {
            unused.setUsedAt(now);
        }
        otpCodes.saveAllAndFlush(unusedCodes);
        String otp = String.format("%06d", random.nextInt(1_000_000));
        OtpCode code = new OtpCode();
        code.setUser(user);
        code.setPurpose(purpose);
        code.setOtpHash(hmac(otp));
        code.setCreatedAt(now);
        code.setExpiresAt(now.plusMinutes(otpExpirationMinutes));
        code.setAttemptCount(0);
        otpCodes.save(code);
        emailSender.sendEmailChangeOtp(email, otp);
    }

    public void confirm(Authentication authentication, ConfirmEmailChangeRequest request) {
        User user = current(authentication);
        String email = request.newEmail().trim().toLowerCase(Locale.ROOT);
        OtpCode code = otpCodes.findTopByUser_IdAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(user.getId(), "EMAIL_CHANGE:" + email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired OTP"));
        if (code.getExpiresAt().isBefore(VietnamTime.now()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired OTP");
        if (code.getAttemptCount() >= 5)
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many OTP attempts");
        if (!hmac(request.otp()).equals(code.getOtpHash())) {
            otpAttempts.incrementFailedAttempt(code.getId());
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired OTP");
        }
        transactions.executeWithoutResult(status -> {
            User lockedUser = users.findByEmailForOtpUpdate(authentication.getName())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required"));
            OtpCode lockedCode = otpCodes.findTopByUser_IdAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(
                            lockedUser.getId(), "EMAIL_CHANGE:" + email)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired OTP"));
            if (lockedCode.getExpiresAt().isBefore(VietnamTime.now())
                    || lockedCode.getAttemptCount() >= 5
                    || !hmac(request.otp()).equals(lockedCode.getOtpHash()))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired OTP");
            if (users.existsByEmail(email))
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already in use");
            if (otpCodes.claimForUse(lockedCode.getId(), VietnamTime.now(), VietnamTime.now()) != 1)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired OTP");
            lockedUser.setEmail(email);
            lockedUser.setSecurityVersion((lockedUser.getSecurityVersion() == null ? 0 : lockedUser.getSecurityVersion()) + 1);
            try {
                users.saveAndFlush(lockedUser);
            } catch (DataIntegrityViolationException ex) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already in use");
            }
            securityTokens.revokeUserSessions(lockedUser.getId());
            audit.record(lockedUser.getId(), "EMAIL_CHANGE", "Email changed");
        });
    }

    private User current(Authentication authentication) {
        if (authentication == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        return users.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required"));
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
