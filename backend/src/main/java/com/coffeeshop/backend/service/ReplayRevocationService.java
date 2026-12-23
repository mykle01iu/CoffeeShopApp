package com.coffeeshop.backend.service;

import com.coffeeshop.backend.util.VietnamTime;

import com.coffeeshop.backend.entity.RefreshToken;
import com.coffeeshop.backend.repository.RefreshTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class ReplayRevocationService {
    private final RefreshTokenRepository refreshTokens;
    private final SecurityAuditService audit;

    public ReplayRevocationService(RefreshTokenRepository refreshTokens, SecurityAuditService audit) {
        this.refreshTokens = refreshTokens;
        this.audit = audit;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void revokeCommitted(String family) {
        LocalDateTime now = VietnamTime.now();
        for (RefreshToken token : refreshTokens.findByTokenFamily(family)) {
            if (token.getRevokedAt() == null) token.setRevokedAt(now);
            audit.record(token.getUser().getId(), "REFRESH_TOKEN_REPLAY", "Token family revoked");
        }
        refreshTokens.flush();
    }
}
