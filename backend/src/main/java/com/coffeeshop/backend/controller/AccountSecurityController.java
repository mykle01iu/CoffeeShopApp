package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.util.VietnamTime;

import com.coffeeshop.backend.dto.ChangePasswordRequest;
import com.coffeeshop.backend.dto.RequestEmailChangeRequest;
import com.coffeeshop.backend.dto.ConfirmEmailChangeRequest;
import com.coffeeshop.backend.entity.User;
import com.coffeeshop.backend.repository.UserRepository;
import com.coffeeshop.backend.service.SecurityTokenService;
import com.coffeeshop.backend.service.EmailChangeService;
import com.coffeeshop.backend.service.SecurityAuditService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/me")
public class AccountSecurityController {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final SecurityTokenService securityTokens;
    private final EmailChangeService emailChanges;
    private final SecurityAuditService audit;

    public AccountSecurityController(UserRepository users, PasswordEncoder passwordEncoder,
                                     SecurityTokenService securityTokens, EmailChangeService emailChanges,
                                     SecurityAuditService audit) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.securityTokens = securityTokens;
        this.emailChanges = emailChanges;
        this.audit = audit;
    }

    @PostMapping("/change-password")
    public Map<String,String> changePassword(@Valid @RequestBody ChangePasswordRequest request,
                                             Authentication authentication) {
        User user = current(authentication);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
        if (passwordEncoder.matches(request.newPassword(), user.getPassword()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "New password must differ");
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        user.setPasswordChangedAt(VietnamTime.now());
        user.setSecurityVersion((user.getSecurityVersion() == null ? 0 : user.getSecurityVersion()) + 1);
        users.saveAndFlush(user);
        securityTokens.revokeUserSessions(user.getId());
        audit.record(user.getId(), "PASSWORD_CHANGE", "Password changed");
        return Map.of("message", "Password changed successfully");
    }

    @DeleteMapping
    public Map<String,String> delete(Authentication authentication) {
        User user = current(authentication);
        if (user.getRole().name().equals("ADMIN")) {
            long admins = users.countByRole(com.coffeeshop.backend.entity.Role.ADMIN);
            if (admins <= 1) throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot disable the final ADMIN");
        }
        user.setEnabled(false);
        user.setSecurityVersion((user.getSecurityVersion() == null ? 0 : user.getSecurityVersion()) + 1);
        users.saveAndFlush(user);
        securityTokens.revokeUserSessions(user.getId());
        audit.record(user.getId(), "ACCOUNT_DISABLED", "Account disabled");
        return Map.of("message", "Account disabled");
    }

    @PostMapping("/email/change/request")
    public Map<String,String> requestEmailChange(@Valid @RequestBody RequestEmailChangeRequest request,
                                                 Authentication authentication) {
        emailChanges.request(authentication, request);
        return Map.of("message", "If the email is available, an OTP has been sent");
    }

    @PostMapping("/email/change/confirm")
    public Map<String,String> confirmEmailChange(@Valid @RequestBody ConfirmEmailChangeRequest request,
                                                 Authentication authentication) {
        emailChanges.confirm(authentication, request);
        return Map.of("message", "Email changed successfully");
    }

    private User current(Authentication authentication) {
        if (authentication == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        return users.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required"));
    }
}
