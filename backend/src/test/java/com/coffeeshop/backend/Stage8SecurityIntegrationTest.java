package com.coffeeshop.backend;

import com.coffeeshop.backend.util.VietnamTime;

import com.coffeeshop.backend.dto.LoginRequest;
import com.coffeeshop.backend.dto.RegisterRequest;
import com.coffeeshop.backend.entity.RefreshToken;
import com.coffeeshop.backend.entity.User;
import com.coffeeshop.backend.entity.OtpCode;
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
import com.coffeeshop.backend.dto.ResetPasswordRequest;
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
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import javax.sql.DataSource;
import org.junit.jupiter.api.Assumptions;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import com.coffeeshop.backend.service.PasswordResetService;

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
    @Autowired DataSource dataSource;
    @Autowired Environment environment;
    @Autowired JdbcTemplate jdbcTemplate;
    @Autowired PasswordResetService passwordReset;

    @BeforeEach
    void clean() {
        refreshTokens.deleteAll();
        otpCodes.deleteAll();
        users.findByEmail("stage8@example.test").ifPresent(users::delete);
        users.findByEmail("stage8-change@example.test").ifPresent(users::delete);
        users.findByEmail("stage8-new@example.test").ifPresent(users::delete);
        for (int i = 0; i < 4; i++) {
            users.findByEmail("stage8-pool-" + i + "@example.test").ifPresent(users::delete);
        }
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
        code.setCreatedAt(VietnamTime.now());
        code.setExpiresAt(VietnamTime.now().plusMinutes(5));
        code.setAttemptCount(0);
        code = otpCodes.saveAndFlush(code);

        LocalDateTime now = VietnamTime.now();
        assertEquals(1, otpCodes.claimForUse(code.getId(), now, now));
        assertEquals(0, otpCodes.claimForUse(code.getId(), now, now));
    }

    @Test
    void resendInvalidatesOldEmailChangeOtpEvenAfterNewOtpIsUsed() {
        User user = authService.register(register());
        var authentication = new UsernamePasswordAuthenticationToken(user.getEmail(), null, List.of());
        String newEmail = "stage8-change@example.test";

        emailChanges.request(authentication, new RequestEmailChangeRequest(newEmail, "Stage8Password123"));
        String oldOtp = mockEmailSender.consumeEmailChangeOtp();
        OtpCode oldCode = otpCodes.findTopByUser_IdAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(
                user.getId(), "EMAIL_CHANGE:" + newEmail).orElseThrow();
        oldCode.setCreatedAt(VietnamTime.now().minusMinutes(2));
        otpCodes.saveAndFlush(oldCode);

        emailChanges.request(authentication, new RequestEmailChangeRequest(newEmail, "Stage8Password123"));
        String newOtp = mockEmailSender.consumeEmailChangeOtp();
        emailChanges.confirm(authentication, new ConfirmEmailChangeRequest(newEmail, newOtp));

        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> emailChanges.confirm(
                        new UsernamePasswordAuthenticationToken(newEmail, null, List.of()),
                        new ConfirmEmailChangeRequest(newEmail, oldOtp)));
    }

    @Test
    void emailChangeResendBeforeConfirmInvalidatesOldOtp() {
        Assumptions.assumeTrue(isMysql8(), "Resend/confirm race test requires MySQL");
        User user = authService.register(register());
        var authentication = new UsernamePasswordAuthenticationToken(user.getEmail(), null, List.of());
        String newEmail = "stage8-change@example.test";
        emailChanges.request(authentication, new RequestEmailChangeRequest(newEmail, "Stage8Password123"));
        String oldOtp = mockEmailSender.consumeEmailChangeOtp();
        makeLatestOtpEligibleForResend(user.getId(), "EMAIL_CHANGE:" + newEmail);

        emailChanges.request(authentication, new RequestEmailChangeRequest(newEmail, "Stage8Password123"));
        mockEmailSender.consumeEmailChangeOtp();
        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> emailChanges.confirm(authentication, new ConfirmEmailChangeRequest(newEmail, oldOtp)));
        assertTrue(users.findByEmail("stage8@example.test").isPresent());
        assertTrue(users.findByEmail(newEmail).isEmpty());
    }

    @Test
    void emailChangeConfirmBeforeResendKeepsAccountAndOtpConsistent() {
        Assumptions.assumeTrue(isMysql8(), "Resend/confirm race test requires MySQL");
        User user = authService.register(register());
        var authentication = new UsernamePasswordAuthenticationToken(user.getEmail(), null, List.of());
        String newEmail = "stage8-change@example.test";
        emailChanges.request(authentication, new RequestEmailChangeRequest(newEmail, "Stage8Password123"));
        String otp = mockEmailSender.consumeEmailChangeOtp();

        emailChanges.confirm(authentication, new ConfirmEmailChangeRequest(newEmail, otp));
        assertTrue(users.findByEmail(newEmail).isPresent());
        assertThrows(RuntimeException.class,
                () -> emailChanges.request(
                        new UsernamePasswordAuthenticationToken(user.getEmail(), null, List.of()),
                        new RequestEmailChangeRequest(newEmail, "Stage8Password123")));
    }

    @Test
    void passwordResetResendBeforeConfirmInvalidatesOldOtp() {
        Assumptions.assumeTrue(isMysql8(), "Resend/reset race test requires MySQL");
        authService.register(register());
        passwordReset.request("stage8@example.test");
        String oldOtp = mockEmailSender.consumePasswordResetOtp();
        User user = users.findByEmail("stage8@example.test").orElseThrow();
        makeLatestOtpEligibleForResend(user.getId(), "PASSWORD_RESET");

        passwordReset.request("stage8@example.test");
        mockEmailSender.consumePasswordResetOtp();
        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> passwordReset.reset(new ResetPasswordRequest(
                        "stage8@example.test", oldOtp, "RaceResetPassword123")));
        assertTrue(passwordEncoder.matches("Stage8Password123",
                users.findByEmail("stage8@example.test").orElseThrow().getPassword()));
    }

    @Test
    void passwordResetConfirmBeforeResendKeepsPasswordAndOtpConsistent() {
        Assumptions.assumeTrue(isMysql8(), "Resend/reset race test requires MySQL");
        authService.register(register());
        passwordReset.request("stage8@example.test");
        String otp = mockEmailSender.consumePasswordResetOtp();

        passwordReset.reset(new ResetPasswordRequest(
                "stage8@example.test", otp, "RaceResetPassword123"));
        passwordReset.request("stage8@example.test");
        mockEmailSender.consumePasswordResetOtp();
        assertTrue(passwordEncoder.matches("RaceResetPassword123",
                users.findByEmail("stage8@example.test").orElseThrow().getPassword()));
    }

    @Test
    void concurrentEmailChangeResendsSerializeAndKeepOnlyOneActiveOtp() throws Exception {
        Assumptions.assumeTrue(isMysql8(), "Concurrent resend test requires MySQL");
        User user = authService.register(register());
        var authentication = new UsernamePasswordAuthenticationToken(user.getEmail(), null, List.of());
        String newEmail = "stage8-change@example.test";

        emailChanges.request(authentication, new RequestEmailChangeRequest(newEmail, "Stage8Password123"));
        mockEmailSender.consumeEmailChangeOtp();
        makeLatestOtpEligibleForResend(user.getId(), "EMAIL_CHANGE:" + newEmail);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        java.util.concurrent.Callable<String> resend = () -> {
            ready.countDown();
            start.await();
            try {
                emailChanges.request(authentication,
                        new RequestEmailChangeRequest(newEmail, "Stage8Password123"));
                return "success";
            } catch (org.springframework.web.server.ResponseStatusException ex) {
                return ex.getStatusCode().value() == 429 ? "cooldown" : "error-" + ex.getStatusCode().value();
            }
        };
        Future<String> first = pool.submit(resend);
        Future<String> second = pool.submit(resend);
        ready.await();
        start.countDown();
        java.util.List<String> outcomes = java.util.List.of(
                first.get(15, java.util.concurrent.TimeUnit.SECONDS),
                second.get(15, java.util.concurrent.TimeUnit.SECONDS));
        assertEquals(1, outcomes.stream().filter("success"::equals).count());
        assertEquals(1, outcomes.stream().filter("cooldown"::equals).count());
        pool.shutdownNow();

        long active = otpCodes.findAll().stream()
                .filter(code -> code.getUser().getId().equals(user.getId()))
                .filter(code -> ("EMAIL_CHANGE:" + newEmail).equals(code.getPurpose()))
                .filter(code -> code.getUsedAt() == null)
                .count();
        assertEquals(1, active);
    }

    @Test
    void concurrentPasswordResetResendsSerializeAndKeepOnlyOneActiveOtp() throws Exception {
        Assumptions.assumeTrue(isMysql8(), "Concurrent resend test requires MySQL");
        authService.register(register());
        passwordReset.request("stage8@example.test");
        mockEmailSender.consumePasswordResetOtp();
        User user = users.findByEmail("stage8@example.test").orElseThrow();
        makeLatestOtpEligibleForResend(user.getId(), "PASSWORD_RESET");

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        java.util.concurrent.Callable<String> resend = () -> {
            ready.countDown();
            start.await();
            try {
                passwordReset.request("stage8@example.test");
                return "success";
            } catch (org.springframework.web.server.ResponseStatusException ex) {
                return ex.getStatusCode().value() == 429 ? "cooldown" : "error-" + ex.getStatusCode().value();
            }
        };
        Future<String> first = pool.submit(resend);
        Future<String> second = pool.submit(resend);
        ready.await();
        start.countDown();
        java.util.List<String> outcomes = java.util.List.of(
                first.get(15, java.util.concurrent.TimeUnit.SECONDS),
                second.get(15, java.util.concurrent.TimeUnit.SECONDS));
        assertEquals(1, outcomes.stream().filter("success"::equals).count());
        assertEquals(1, outcomes.stream().filter("cooldown"::equals).count());
        pool.shutdownNow();

        long active = otpCodes.findAll().stream()
                .filter(code -> code.getUser().getId().equals(user.getId()))
                .filter(code -> "PASSWORD_RESET".equals(code.getPurpose()))
                .filter(code -> code.getUsedAt() == null)
                .count();
        assertEquals(1, active);
    }

    @Test
    void overlappingEmailChangeResendAndConfirmCannotDoubleClaimOrChangeAccount() throws Exception {
        Assumptions.assumeTrue(isMysql8(), "Resend/confirm race test requires MySQL");
        User user = authService.register(register());
        var authentication = new UsernamePasswordAuthenticationToken(user.getEmail(), null, List.of());
        String newEmail = "stage8-change@example.test";
        emailChanges.request(authentication, new RequestEmailChangeRequest(newEmail, "Stage8Password123"));
        String oldOtp = mockEmailSender.consumeEmailChangeOtp();
        makeLatestOtpEligibleForResend(user.getId(), "EMAIL_CHANGE:" + newEmail);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        Future<Boolean> resend = pool.submit(() -> {
            ready.countDown();
            start.await();
            try {
                emailChanges.request(authentication,
                        new RequestEmailChangeRequest(newEmail, "Stage8Password123"));
                mockEmailSender.consumeEmailChangeOtp();
                return true;
            } catch (RuntimeException ex) {
                return false;
            }
        });
        Future<Boolean> confirm = pool.submit(() -> {
            ready.countDown();
            start.await();
            try {
                emailChanges.confirm(authentication,
                        new ConfirmEmailChangeRequest(newEmail, oldOtp));
                return true;
            } catch (RuntimeException ex) {
                return false;
            }
        });
        ready.await();
        start.countDown();
        resend.get();
        confirm.get();
        pool.shutdown();

        long matchingEmailRows = users.findAll().stream()
                .filter(candidate -> newEmail.equalsIgnoreCase(candidate.getEmail())).count();
        assertTrue(matchingEmailRows <= 1);
        if (confirm.get()) {
            assertTrue(users.findByEmail(newEmail).isPresent());
            assertTrue(users.findByEmail("stage8@example.test").isEmpty());
        } else {
            assertTrue(users.findByEmail("stage8@example.test").isPresent());
        }
    }

    @Test
    void overlappingPasswordResetResendAndConfirmCannotDoubleClaimOrChangePassword() throws Exception {
        Assumptions.assumeTrue(isMysql8(), "Resend/reset race test requires MySQL");
        authService.register(register());
        passwordReset.request("stage8@example.test");
        String oldOtp = mockEmailSender.consumePasswordResetOtp();
        User user = users.findByEmail("stage8@example.test").orElseThrow();
        makeLatestOtpEligibleForResend(user.getId(), "PASSWORD_RESET");

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        Future<Boolean> resend = pool.submit(() -> {
            ready.countDown();
            start.await();
            try {
                passwordReset.request("stage8@example.test");
                mockEmailSender.consumePasswordResetOtp();
                return true;
            } catch (RuntimeException ex) {
                return false;
            }
        });
        Future<Boolean> reset = pool.submit(() -> {
            ready.countDown();
            start.await();
            try {
                passwordReset.reset(new ResetPasswordRequest(
                        "stage8@example.test", oldOtp, "RaceResetPassword123"));
                return true;
            } catch (RuntimeException ex) {
                return false;
            }
        });
        ready.await();
        start.countDown();
        resend.get();
        reset.get();
        pool.shutdown();

        if (reset.get()) {
            assertTrue(passwordEncoder.matches("RaceResetPassword123",
                    users.findByEmail("stage8@example.test").orElseThrow().getPassword()));
        } else {
            assertTrue(passwordEncoder.matches("Stage8Password123",
                    users.findByEmail("stage8@example.test").orElseThrow().getPassword()));
        }
    }

    private void makeLatestOtpEligibleForResend(Long userId, String purpose) {
        OtpCode code = otpCodes.findTopByUser_IdAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(userId, purpose)
                .orElseThrow();
        code.setCreatedAt(VietnamTime.now().minusMinutes(2));
        otpCodes.saveAndFlush(code);
    }

    @Test
    void twoRequestsConfirmingSameOtpAllowOnlyOneSuccess() throws Exception {
        Assumptions.assumeTrue(isMysql8(), "Concurrent two-request OTP claim test requires MySQL");
        User user = authService.register(register());
        var authentication = new UsernamePasswordAuthenticationToken(user.getEmail(), null, List.of());
        String newEmail = "stage8-change@example.test";
        emailChanges.request(authentication, new RequestEmailChangeRequest(newEmail, "Stage8Password123"));
        String otp = mockEmailSender.consumeEmailChangeOtp();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        java.util.concurrent.Callable<Boolean> confirm = () -> {
            start.await();
            try {
                emailChanges.confirm(authentication,
                        new ConfirmEmailChangeRequest(newEmail, otp));
                return true;
            } catch (org.springframework.web.server.ResponseStatusException ex) {
                return false;
            }
        };
        Future<Boolean> first = pool.submit(confirm);
        Future<Boolean> second = pool.submit(confirm);
        start.countDown();
        int successes = (first.get() ? 1 : 0) + (second.get() ? 1 : 0);
        pool.shutdown();
        assertEquals(1, successes);
    }

    @Test
    void emailChangeSuccessRevokesOldLoginJwtAndRefreshToken() {
        User user = authService.register(register());
        String oldJwt = jwtService.generateToken(user);
        String refresh = tokens.issueRefreshToken(user);
        var authentication = new UsernamePasswordAuthenticationToken(user.getEmail(), null, List.of());
        String newEmail = "stage8-new@example.test";

        emailChanges.request(authentication, new RequestEmailChangeRequest(newEmail, "Stage8Password123"));
        String otp = mockEmailSender.consumeEmailChangeOtp();
        emailChanges.confirm(authentication, new ConfirmEmailChangeRequest(newEmail, otp));

        assertTrue(users.findByEmail(newEmail).isPresent());
        assertTrue(users.findByEmail("stage8@example.test").isEmpty());
        assertNotNull(authService.login(login(newEmail, "Stage8Password123")));
        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> authService.login(login("stage8@example.test", "Stage8Password123")));
        assertTrue(refreshTokens.findAll().stream()
                .allMatch(token -> token.getRevokedAt() != null));
        User changed = users.findByEmail(newEmail).orElseThrow();
        assertNotEquals(jwtService.extractSecurityVersion(oldJwt), changed.getSecurityVersion());
    }

    @Test
    void failedEmailUpdateRollsBackAtomicOtpClaim() {
        Assumptions.assumeTrue(isMysql8(), "Database constraint rollback test requires MySQL");
        User user = authService.register(register());
        var authentication = new UsernamePasswordAuthenticationToken(user.getEmail(), null, List.of());
        String oversizedEmail = "x".repeat(256) + "@example.test";

        emailChanges.request(authentication,
                new RequestEmailChangeRequest(oversizedEmail, "Stage8Password123"));
        String otp = mockEmailSender.consumeEmailChangeOtp();

        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> emailChanges.confirm(authentication,
                        new ConfirmEmailChangeRequest(oversizedEmail, otp)));

        OtpCode code = otpCodes.findTopByUser_IdAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(
                user.getId(), "EMAIL_CHANGE:" + oversizedEmail).orElseThrow();
        assertNull(code.getUsedAt());
        assertTrue(users.findByEmail("stage8@example.test").isPresent());
    }

    @Test
    void failedPasswordUpdateRollsBackAtomicOtpClaim() {
        Assumptions.assumeTrue(isMysql8(), "Database constraint rollback test requires MySQL");
        User user = authService.register(register());
        user.setPassword("existing-allowed");
        users.saveAndFlush(user);
        jdbcTemplate.execute("ALTER TABLE users ADD CONSTRAINT chk_otp_password_rollback " +
                "CHECK (NOT (email = 'stage8@example.test' AND password <> 'existing-allowed'))");
        try {
            passwordReset.request("stage8@example.test");
            String otp = mockEmailSender.consumePasswordResetOtp();
            assertThrows(RuntimeException.class,
                    () -> passwordReset.reset(new ResetPasswordRequest(
                            "stage8@example.test", otp, "NewStage8Password123")));

            OtpCode code = otpCodes.findTopByUser_IdAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(
                    user.getId(), "PASSWORD_RESET").orElseThrow();
            assertNull(code.getUsedAt());
            assertEquals("existing-allowed",
                    users.findByEmail("stage8@example.test").orElseThrow().getPassword());
        } finally {
            jdbcTemplate.execute("ALTER TABLE users DROP CONSTRAINT chk_otp_password_rollback");
        }
    }

    @Test
    void concurrentWrongAttemptsUseIndependentTransactionsAndStopAtFive() throws Exception {
        Assumptions.assumeTrue(isMysql8(), "Independent-transaction concurrency test requires MySQL");
        User user = authService.register(register());
        var authentication = new UsernamePasswordAuthenticationToken(user.getEmail(), null, List.of());
        emailChanges.request(authentication,
                new RequestEmailChangeRequest("stage8-change@example.test", "Stage8Password123"));
        mockEmailSender.consumeEmailChangeOtp();

        ExecutorService pool = Executors.newFixedThreadPool(8);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> futures = new java.util.ArrayList<>();
        for (int i = 0; i < 12; i++) {
            futures.add(pool.submit(() -> {
                start.await();
                try {
                    emailChanges.confirm(authentication,
                            new ConfirmEmailChangeRequest("stage8-change@example.test", "wrong"));
                    return false;
                } catch (org.springframework.web.server.ResponseStatusException ex) {
                    return true;
                }
            }));
        }
        start.countDown();
        for (Future<Boolean> future : futures) assertTrue(future.get());
        pool.shutdown();

        OtpCode code = otpCodes.findTopByUser_IdAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(
                user.getId(), "EMAIL_CHANGE:stage8-change@example.test").orElseThrow();
        assertEquals(5, code.getAttemptCount());
    }

    @Test
    void boundedWrongAttemptConcurrencyAcrossUsersCompletesWithoutPoolFailure() throws Exception {
        Assumptions.assumeTrue(isMysql8(), "Bounded pool test requires MySQL");
        java.util.ArrayList<User> testUsers = new java.util.ArrayList<>();
        java.util.ArrayList<org.springframework.security.core.Authentication> authentications =
                new java.util.ArrayList<>();
        for (int i = 0; i < 4; i++) {
            RegisterRequest request = register();
            request.setEmail("stage8-pool-" + i + "@example.test");
            request.setPhone("091234568" + i);
            User user = authService.register(request);
            testUsers.add(user);
            authentications.add(new UsernamePasswordAuthenticationToken(user.getEmail(), null, List.of()));
            emailChanges.request(authentications.get(i),
                    new RequestEmailChangeRequest("stage8-pool-change-" + i + "@example.test",
                            "Stage8Password123"));
            mockEmailSender.consumeEmailChangeOtp();
        }

        ExecutorService pool = Executors.newFixedThreadPool(8);
        CountDownLatch ready = new CountDownLatch(8);
        CountDownLatch start = new CountDownLatch(1);
        java.util.ArrayList<Future<Boolean>> futures = new java.util.ArrayList<>();
        for (int i = 0; i < 8; i++) {
            int userIndex = i % testUsers.size();
            futures.add(pool.submit(() -> {
                ready.countDown();
                start.await();
                try {
                    emailChanges.confirm(authentications.get(userIndex),
                            new ConfirmEmailChangeRequest(
                                    "stage8-pool-change-" + userIndex + "@example.test", "wrong"));
                    return false;
                } catch (org.springframework.web.server.ResponseStatusException ex) {
                    return ex.getStatusCode().value() == 400 || ex.getStatusCode().value() == 429;
                }
            }));
        }
        ready.await();
        start.countDown();
        for (Future<Boolean> future : futures) {
            assertTrue(future.get(30, java.util.concurrent.TimeUnit.SECONDS));
        }
        pool.shutdownNow();

        for (int i = 0; i < testUsers.size(); i++) {
            OtpCode code = otpCodes.findTopByUser_IdAndPurposeAndUsedAtIsNullOrderByCreatedAtDesc(
                    testUsers.get(i).getId(),
                    "EMAIL_CHANGE:stage8-pool-change-" + i + "@example.test").orElseThrow();
            assertTrue(code.getAttemptCount() <= 5);
        }
    }

    @Test
    void twoIndependentJdbcConnectionsClaimOneOtpAtomically() throws Exception {
        Assumptions.assumeTrue(isMysql8(), "Two-connection atomic claim test requires MySQL");
        OtpCode code = createClaimTestOtp();
        String update = "UPDATE otp_codes SET used_at = NOW() " +
                "WHERE id = ? AND used_at IS NULL AND expires_at > NOW() AND attempt_count < 5";
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        java.util.concurrent.Callable<Integer> claimant = () -> {
            try (Connection connection = dataSource.getConnection()) {
                connection.setAutoCommit(false);
                ready.countDown();
                start.await();
                try (PreparedStatement statement = connection.prepareStatement(update)) {
                    statement.setLong(1, code.getId());
                    int updated = statement.executeUpdate();
                    connection.commit();
                    return updated;
                }
            }
        };
        Future<Integer> first = pool.submit(claimant);
        Future<Integer> second = pool.submit(claimant);
        ready.await();
        start.countDown();
        int claimCount = first.get() + second.get();
        pool.shutdown();
        assertEquals(1, claimCount);
    }

    private OtpCode createClaimTestOtp() {
        User user = authService.register(register());
        OtpCode code = new OtpCode();
        code.setUser(user);
        code.setPurpose("PASSWORD_RESET");
        code.setOtpHash("0".repeat(64));
        code.setCreatedAt(VietnamTime.now());
        code.setExpiresAt(VietnamTime.now().plusMinutes(5));
        code.setAttemptCount(0);
        return otpCodes.saveAndFlush(code);
    }

    private boolean isMysql8() {
        try (Connection connection = dataSource.getConnection()) {
            String product = connection.getMetaData().getDatabaseProductName();
            String version = connection.getMetaData().getDatabaseProductVersion();
            return "MySQL".equalsIgnoreCase(product) && version.startsWith("8.");
        } catch (Exception ex) {
            return false;
        }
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
