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
import com.coffeeshop.backend.service.EmailChangeService;
import com.coffeeshop.backend.service.SecurityTokenService;
import com.coffeeshop.backend.dto.RequestEmailChangeRequest;
import com.coffeeshop.backend.dto.ConfirmEmailChangeRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.util.List;
import java.time.LocalDateTime;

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
    @Autowired EmailChangeService emailChanges;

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
    void emailChangeRequestSupportsPurposeLongerThanLegacyLimit() {
        User user = authService.register(register());
        var authentication = new UsernamePasswordAuthenticationToken(user.getEmail(), null, List.of());
        String newEmail = "long-email-address-for-otp-purpose@example.test";
        emailChanges.request(authentication,
                new RequestEmailChangeRequest(newEmail, "Stage8Password123"));

        assertNotNull(mockEmailSender.consumeEmailChangeOtp());
        var code = otpCodes.findTopByUser_IdAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(
                        user.getId(), "EMAIL_CHANGE:" + newEmail)
                .orElseThrow();
        assertTrue(code.getPurpose().length() > 30);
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
    void emailChangeWrongOtpAttemptIsPersistedAndBlocksAtFiveAttempts() {
        User user = authService.register(register());
        var authentication = new UsernamePasswordAuthenticationToken(user.getEmail(), null, List.of());
        emailChanges.request(authentication,
                new RequestEmailChangeRequest("stage8-change@example.test", "Stage8Password123"));
        assertNotNull(mockEmailSender.consumeEmailChangeOtp());

        for (int i = 0; i < 5; i++) {
            assertThrows(org.springframework.web.server.ResponseStatusException.class,
                    () -> emailChanges.confirm(authentication,
                            new ConfirmEmailChangeRequest("stage8-change@example.test", "000000")));
        }

        var code = otpCodes.findTopByUser_IdAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(
                        user.getId(), "EMAIL_CHANGE:stage8-change@example.test")
                .orElseThrow();
        assertTrue(code.getAttemptCount() >= 5);
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    void otpClaimIsAtomicForConcurrentUse() {
        User user = authService.register(register());
        var code = new com.coffeeshop.backend.entity.OtpCode();
        code.setUser(user);
        code.setPurpose("PASSWORD_RESET");
        code.setOtpHash("0".repeat(64));
        code.setCreatedAt(LocalDateTime.now());
        code.setExpiresAt(LocalDateTime.now().plusMinutes(5));
        code.setAttemptCount(0);
        code = otpCodes.saveAndFlush(code);

        LocalDateTime now = LocalDateTime.now();
        assertEquals(1, otpCodes.claimForUse(code.getId(), now, now));
        assertEquals(0, otpCodes.claimForUse(code.getId(), now, now));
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
