package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.dto.AuthResponse;
import com.coffeeshop.backend.dto.LoginRequest;
import com.coffeeshop.backend.dto.RegisterRequest;
import com.coffeeshop.backend.dto.RefreshRequest;
import com.coffeeshop.backend.dto.ForgotPasswordRequest;
import com.coffeeshop.backend.dto.ResetPasswordRequest;
import com.coffeeshop.backend.dto.TokenResponse;
import com.coffeeshop.backend.entity.User;
import com.coffeeshop.backend.security.JwtService;
import com.coffeeshop.backend.service.AuthService;
import com.coffeeshop.backend.service.SecurityTokenService;
import com.coffeeshop.backend.service.PasswordResetService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;
    private final SecurityTokenService securityTokenService;
    private final PasswordResetService passwordResetService;

    public AuthController(AuthService authService,
                          JwtService jwtService,
                          SecurityTokenService securityTokenService,
                          PasswordResetService passwordResetService) {
        this.authService = authService;
        this.jwtService = jwtService;
        this.securityTokenService = securityTokenService;
        this.passwordResetService = passwordResetService;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(
            @Valid @RequestBody RegisterRequest request) {

        User user = authService.register(request);

        Map<String, Object> response = new HashMap<>();
        response.put("id", user.getId());
        response.put("name", user.getName());
        response.put("email", user.getEmail());
        response.put("role", user.getRole());

        return ResponseEntity.ok(response);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @Valid @RequestBody LoginRequest request) {

        User user = authService.login(request);

        String token = jwtService.generateToken(user);

        String refreshToken = securityTokenService.issueRefreshToken(user);
        AuthResponse response = new AuthResponse(token, user.getName(), user.getEmail(), user.getRole().name(), refreshToken);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        String[] rotated = securityTokenService.rotate(request.refreshToken());
        // Refresh response needs identity; access token subject is resolved without a second DB lookup.
        String email = jwtService.extractEmail(rotated[0]);
        return ResponseEntity.ok(new AuthResponse(rotated[0], null, email, null, rotated[1]));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestBody(required=false) RefreshRequest request) {
        if (request != null) securityTokenService.logout(request.refreshToken());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String,String>> forgot(@Valid @RequestBody ForgotPasswordRequest request) {
        passwordResetService.request(request.identifier());
        return ResponseEntity.ok(Map.of("message", "If the account exists, an OTP has been sent"));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String,String>> reset(@Valid @RequestBody ResetPasswordRequest request) {
        passwordResetService.reset(request);
        return ResponseEntity.ok(Map.of("message", "Password reset successfully"));
    }
}
