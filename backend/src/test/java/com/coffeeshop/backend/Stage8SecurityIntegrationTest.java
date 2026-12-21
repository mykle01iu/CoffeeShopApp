package com.coffeeshop.backend;

import com.coffeeshop.backend.dto.LoginRequest;
import com.coffeeshop.backend.dto.RegisterRequest;
import com.coffeeshop.backend.entity.RefreshToken;
import com.coffeeshop.backend.entity.User;
import com.coffeeshop.backend.repository.RefreshTokenRepository;
import com.coffeeshop.backend.repository.OtpCodeRepository;
import com.coffeeshop.backend.repository.UserRepository;
import com.coffeeshop.backend.security.JwtService;
import com.coffeeshop.backend.service.AuthService;
import com.coffeeshop.backend.service.MockEmailSender;
import com.coffeeshop.backend.service.SecurityTokenService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class Stage8SecurityIntegrationTest {
    private static final String TEST_JWT_KEY =
            "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWYwMTIzNDU2Nzg5YWJjZGVm";

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("jwt.secret", () -> TEST_JWT_KEY);
    }

    @Autowired MockMvc mvc;
    @Autowired AuthService authService;
    @Autowired SecurityTokenService tokens;
    @Autowired RefreshTokenRepository refreshTokens;
    @Autowired OtpCodeRepository otpCodes;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired MockEmailSender mockEmailSender;
    @Autowired JwtService jwtService;

    @BeforeEach
    void clean() {
        refreshTokens.deleteAll();
        otpCodes.deleteAll();
        users.findByEmail("stage8@example.test").ifPresent(users::delete);
    }

    @Test
    void emailAndPhoneLoginRemainCompatible() {
        User user = authService.register(register());
        assertNotNull(authService.login(login("stage8@example.test", "Stage8Password123")));
        assertNotNull(authService.login(login("+84912345678", "Stage8Password123")));
        assertNotNull(user);
    }

    @Test
    void mockOtpResetRotatesPasswordAndRevokesSessions() throws Exception {
        User user = authService.register(register());
        String refresh = tokens.issueRefreshToken(user);
        mvc.perform(post("/api/auth/forgot-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"stage8@example.test\"}"))
                .andExpect(status().isOk());
        String otp = mockEmailSender.consumePasswordResetOtp();
        assertNotNull(otp);
        assertFalse(otp.isBlank());
        mvc.perform(post("/api/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"stage8@example.test\",\"otp\":\"" + otp +
                                "\",\"newPassword\":\"NewStage8Password123\"}"))
                .andExpect(status().isOk());
        assertFalse(passwordEncoder.matches("Stage8Password123", users.findByEmail("stage8@example.test").orElseThrow().getPassword()));
        assertTrue(passwordEncoder.matches("NewStage8Password123", users.findByEmail("stage8@example.test").orElseThrow().getPassword()));
        assertTrue(refreshTokens.findAll().stream().allMatch(t -> t.getRevokedAt() != null));
    }

    @Test
    void refreshRotationAndReplayRevokesFamily() {
        User user = authService.register(register());
        String original = tokens.issueRefreshToken(user);
        String[] rotated = tokens.rotate(original);
        assertNotNull(rotated[0]);
        assertNotNull(rotated[1]);
        org.springframework.web.server.ResponseStatusException replay =
                assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> tokens.rotate(original));
        assertEquals(401, replay.getStatusCode().value());
        List<RefreshToken> family = refreshTokens.findAll();
        assertFalse(family.isEmpty());
        assertTrue(family.stream().allMatch(t -> t.getRevokedAt() != null));
    }

    @Test
    void loginResponseAndForgotPasswordDoNotExposeOtpOrPasswordHash() throws Exception {
        authService.register(register());
        String login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"stage8@example.test\",\"password\":\"Stage8Password123\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertFalse(login.contains("Stage8Password123"));
        assertFalse(login.toLowerCase().contains("password"));
        String forgot = mvc.perform(post("/api/auth/forgot-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"missing@example.test\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertFalse(forgot.matches(".*\\d{6}.*"));
    }

    private RegisterRequest register() {
        RegisterRequest request = new RegisterRequest();
        request.setName("Stage8");
        request.setEmail("stage8@example.test");
        request.setPhone("0912345678");
        request.setPassword("Stage8Password123");
        return request;
    }

    private LoginRequest login(String identifier, String password) {
        LoginRequest request = new LoginRequest();
        request.setIdentifier(identifier);
        request.setPassword(password);
        return request;
    }
}
