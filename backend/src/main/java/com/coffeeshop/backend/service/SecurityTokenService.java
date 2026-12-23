package com.coffeeshop.backend.service;

import com.coffeeshop.backend.util.VietnamTime;

import com.coffeeshop.backend.entity.RefreshToken;
import com.coffeeshop.backend.entity.User;
import com.coffeeshop.backend.repository.RefreshTokenRepository;
import com.coffeeshop.backend.repository.UserRepository;
import com.coffeeshop.backend.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

@Service
public class SecurityTokenService {
    private final RefreshTokenRepository refreshTokens;
    private final UserRepository users;
    private final JwtService jwtService;
    private final ReplayRevocationService replayRevocationService;
    private final SecureRandom random = new SecureRandom();

    @Value("${mocmien.security.refresh-expiration-days:30}")
    private long refreshExpirationDays;

    public SecurityTokenService(RefreshTokenRepository refreshTokens, UserRepository users, JwtService jwtService,
                                ReplayRevocationService replayRevocationService) {
        this.refreshTokens = refreshTokens;
        this.users = users;
        this.jwtService = jwtService;
        this.replayRevocationService = replayRevocationService;
    }

    @Transactional
    public String issueRefreshToken(User user) {
        String raw = randomToken();
        RefreshToken token = new RefreshToken(user, hash(raw), UUID.randomUUID().toString(),
                VietnamTime.now().plusDays(refreshExpirationDays));
        refreshTokens.save(token);
        return raw;
    }

    @Transactional
    public String[] rotate(String raw) {
        String hash = hash(raw);
        RefreshToken current = refreshTokens.findByTokenHashForUpdate(hash)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token is invalid"));
        LocalDateTime now = VietnamTime.now();
        if (current.getRevokedAt() != null) {
            replayRevocationService.revokeCommitted(current.getTokenFamily());
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token replay detected");
        }
        if (current.getExpiresAt().isBefore(now)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token has expired");
        }
        if (!Boolean.TRUE.equals(current.getUser().getEnabled())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account is disabled");
        }
        current.setLastUsedAt(now);
        current.setRevokedAt(now);
        refreshTokens.save(current);
        String replacement = randomToken();
        RefreshToken next = new RefreshToken(current.getUser(), hash(replacement), current.getTokenFamily(),
                now.plusDays(refreshExpirationDays));
        refreshTokens.save(next);
        return new String[]{jwtService.generateToken(current.getUser()), replacement};
    }

    @Transactional
    public void logout(String raw) {
        if (raw == null || raw.isBlank()) return;
        RefreshToken token = refreshTokens.findByTokenHashForUpdate(hash(raw)).orElse(null);
        if (token != null) revokeFamily(token.getTokenFamily());
    }

    @Transactional
    public void revokeUserSessions(Long userId) {
        List<RefreshToken> tokens = refreshTokens.findAll().stream()
                .filter(t -> t.getUser() != null && t.getUser().getId().equals(userId)).toList();
        LocalDateTime now = VietnamTime.now();
        tokens.forEach(t -> t.setRevokedAt(now));
        refreshTokens.saveAll(tokens);
    }

    private void revokeFamily(String family) {
        LocalDateTime now = VietnamTime.now();
        for (RefreshToken token : refreshTokens.findByTokenFamily(family)) {
            if (token.getRevokedAt() == null) token.setRevokedAt(now);
        }
        refreshTokens.saveAll(refreshTokens.findByTokenFamily(family));
    }

    public static String hash(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return java.util.HexFormat.of().formatHex(digest.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    private String randomToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
