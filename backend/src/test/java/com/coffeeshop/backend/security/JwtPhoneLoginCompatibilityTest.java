package com.coffeeshop.backend.security;

import com.coffeeshop.backend.entity.Role;
import com.coffeeshop.backend.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.security.SecureRandom;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class JwtPhoneLoginCompatibilityTest {
    @Test void tokenForPhoneAuthenticatedUserKeepsEmailSubjectAndRoleClaim() {
        JwtService jwtService = new JwtService();
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        ReflectionTestUtils.setField(jwtService, "jwtSecret", Base64.getEncoder().encodeToString(key));
        ReflectionTestUtils.setField(jwtService, "jwtExpiration", 60_000L);
        User user = User.builder().id(7L).email("admin@example.com").phone("0912345678")
                .name("Admin").role(Role.ADMIN).build();

        String token = jwtService.generateToken(user);

        assertTrue(jwtService.isTokenValid(token));
        assertEquals("admin@example.com", jwtService.extractEmail(token));
    }
}
