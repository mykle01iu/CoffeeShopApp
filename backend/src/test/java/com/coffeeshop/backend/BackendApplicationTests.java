package com.coffeeshop.backend;

import com.coffeeshop.backend.dto.RegisterRequest;
import com.coffeeshop.backend.entity.User;
import com.coffeeshop.backend.repository.UserRepository;
import com.coffeeshop.backend.service.AuthService;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
class BackendApplicationTests {
    private static final String TEST_JWT_KEY = createTestJwtKey();
    private static final String TEST_PHONE = "0987654321";
    private static final String PHONE_USER_EMAIL = "phone-user-integration@example.test";
    private static final String LEGACY_EMAIL_ONE = "legacy-one-integration@example.test";
    private static final String LEGACY_EMAIL_TWO = "legacy-two-integration@example.test";
    private static final String TEST_PASSWORD = "IntegrationPassword123";

    @Autowired private AuthService authService;
    @Autowired private UserRepository userRepository;
    @Autowired private MockMvc mockMvc;
    private String concurrentEmailOne;
    private String concurrentEmailTwo;

    @DynamicPropertySource
    static void testProperties(DynamicPropertyRegistry registry) {
        registry.add("jwt.secret", () -> TEST_JWT_KEY);
    }

    @BeforeEach
    void cleanFixtures() {
        userRepository.findByPhone(TEST_PHONE).ifPresent(userRepository::delete);
        userRepository.findByEmail(PHONE_USER_EMAIL).ifPresent(userRepository::delete);
        userRepository.findByEmail(LEGACY_EMAIL_ONE).ifPresent(userRepository::delete);
        userRepository.findByEmail(LEGACY_EMAIL_TWO).ifPresent(userRepository::delete);
    }

    @AfterEach
    void removeFixtures() {
        userRepository.findByPhone(TEST_PHONE).ifPresent(userRepository::delete);
        if (concurrentEmailOne != null) userRepository.findByEmail(concurrentEmailOne).ifPresent(userRepository::delete);
        if (concurrentEmailTwo != null) userRepository.findByEmail(concurrentEmailTwo).ifPresent(userRepository::delete);
        userRepository.findByEmail(PHONE_USER_EMAIL).ifPresent(userRepository::delete);
        userRepository.findByEmail(LEGACY_EMAIL_ONE).ifPresent(userRepository::delete);
        userRepository.findByEmail(LEGACY_EMAIL_TWO).ifPresent(userRepository::delete);
    }

    @Test
    void contextLoads() { }

    @Test
    void legacyAccountsWithoutPhoneCanCoexistAndKeepTheirEmails() {
        User first = userRepository.saveAndFlush(legacyUser(LEGACY_EMAIL_ONE));
        User second = userRepository.saveAndFlush(legacyUser(LEGACY_EMAIL_TWO));

        assertNull(first.getPhone());
        assertNull(second.getPhone());
        assertTrue(userRepository.findByEmail(LEGACY_EMAIL_ONE).isPresent());
        assertTrue(userRepository.findByEmail(LEGACY_EMAIL_TWO).isPresent());
    }

    @Test
    void userLoggedInByPhoneCannotAccessAdminApi() throws Exception {
        User user = authService.register(register(PHONE_USER_EMAIL, TEST_PHONE));
        assertEquals("USER", user.getRole().name());

        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"identifier":"+84987654321","password":"IntegrationPassword123"}
                                """))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = JsonMapper.builder().build().readTree(response).get("token").asText();

        mockMvc.perform(get("/api/users/admin/page")
                        .header("Authorization", "Bearer " + token))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
    }

    @Test
    void concurrentRegistrationsWithSamePhoneLeaveExactlyOneAccount() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "");
        concurrentEmailOne = "race-one-" + suffix + "@example.test";
        concurrentEmailTwo = "race-two-" + suffix + "@example.test";
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Integer> first = executor.submit(() -> registerConcurrently(concurrentEmailOne, ready, start));
            Future<Integer> second = executor.submit(() -> registerConcurrently(concurrentEmailTwo, ready, start));
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();
            int firstStatus = first.get(30, TimeUnit.SECONDS);
            int secondStatus = second.get(30, TimeUnit.SECONDS);
            assertEquals(1, (firstStatus == 200 ? 1 : 0) + (secondStatus == 200 ? 1 : 0));
            assertEquals(1, (firstStatus == 400 ? 1 : 0) + (secondStatus == 400 ? 1 : 0));
            assertTrue(userRepository.findByPhone(TEST_PHONE).isPresent());
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }

    private int registerConcurrently(String email, CountDownLatch ready, CountDownLatch start) throws Exception {
        ready.countDown();
        assertTrue(start.await(10, TimeUnit.SECONDS));
        try {
            authService.register(register(email, TEST_PHONE));
            return 200;
        } catch (org.springframework.web.server.ResponseStatusException ex) {
            return ex.getStatusCode().value();
        }
    }

    private static RegisterRequest register(String email, String phone) {
        RegisterRequest request = new RegisterRequest();
        request.setName("Integration User");
        request.setEmail(email);
        request.setPhone(phone);
        request.setPassword(TEST_PASSWORD);
        return request;
    }

    private static User legacyUser(String email) {
        return User.builder().name("Legacy account").email(email)
                .password("already-encoded-test-hash").role(com.coffeeshop.backend.entity.Role.USER).build();
    }

    private static String createTestJwtKey() {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }
}
