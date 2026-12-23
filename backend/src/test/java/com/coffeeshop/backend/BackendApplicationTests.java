package com.coffeeshop.backend;

import com.coffeeshop.backend.dto.RegisterRequest;
import com.coffeeshop.backend.entity.Order;
import com.coffeeshop.backend.entity.Role;
import com.coffeeshop.backend.entity.User;
import com.coffeeshop.backend.repository.OrderRepository;
import com.coffeeshop.backend.repository.AddressRepository;
import com.coffeeshop.backend.repository.UserRepository;
import com.coffeeshop.backend.service.AuthService;
import com.coffeeshop.backend.service.AddressService;
import com.coffeeshop.backend.dto.AddressRequest;
import com.coffeeshop.backend.security.JwtService;
import com.fasterxml.jackson.databind.json.JsonMapper;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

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
    private static final String ORDER_ADMIN_EMAIL = "orders-admin-integration@example.test";
    private static final String ORDER_CUSTOMER_EMAIL = "orders-customer-phone@example.test";
    private static final String ORDER_LEGACY_CUSTOMER_EMAIL = "orders-customer-no-phone@example.test";
    private static final String ADDRESS_OWNER_EMAIL = "address-owner@example.test";
    private static final String ADDRESS_OTHER_EMAIL = "address-other@example.test";
    private static final String TEST_PASSWORD = "IntegrationPassword123";

    @Autowired private AuthService authService;
    @Autowired private UserRepository userRepository;
    @Autowired private com.coffeeshop.backend.repository.RefreshTokenRepository refreshTokenRepository;
    @Autowired private com.coffeeshop.backend.repository.OtpCodeRepository otpCodeRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private MockMvc mockMvc;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;
    @Autowired private AddressService addressService;
    @Autowired private AddressRepository addressRepository;
    @Autowired private EntityManagerFactory entityManagerFactory;
    private String concurrentEmailOne;
    private String concurrentEmailTwo;

    @DynamicPropertySource
    static void testProperties(DynamicPropertyRegistry registry) {
        registry.add("jwt.secret", () -> TEST_JWT_KEY);
    }

    @BeforeEach
    void cleanFixtures() {
        refreshTokenRepository.deleteAll();
        otpCodeRepository.deleteAll();
        orderRepository.deleteAll();
        removeAddresses(ADDRESS_OWNER_EMAIL);
        removeAddresses(ADDRESS_OTHER_EMAIL);
        userRepository.findByPhone(TEST_PHONE).ifPresent(userRepository::delete);
        userRepository.findByEmail(PHONE_USER_EMAIL).ifPresent(userRepository::delete);
        userRepository.findByEmail(LEGACY_EMAIL_ONE).ifPresent(userRepository::delete);
        userRepository.findByEmail(LEGACY_EMAIL_TWO).ifPresent(userRepository::delete);
        userRepository.findByEmail(ORDER_ADMIN_EMAIL).ifPresent(userRepository::delete);
        userRepository.findByEmail(ORDER_CUSTOMER_EMAIL).ifPresent(userRepository::delete);
        userRepository.findByEmail(ORDER_LEGACY_CUSTOMER_EMAIL).ifPresent(userRepository::delete);
        userRepository.findByEmail(ADDRESS_OWNER_EMAIL).ifPresent(userRepository::delete);
        userRepository.findByEmail(ADDRESS_OTHER_EMAIL).ifPresent(userRepository::delete);
    }

    @AfterEach
    void removeFixtures() {
        refreshTokenRepository.deleteAll();
        otpCodeRepository.deleteAll();
        orderRepository.deleteAll();
        removeAddresses(ADDRESS_OWNER_EMAIL);
        removeAddresses(ADDRESS_OTHER_EMAIL);
        userRepository.findByPhone(TEST_PHONE).ifPresent(userRepository::delete);
        if (concurrentEmailOne != null) userRepository.findByEmail(concurrentEmailOne).ifPresent(userRepository::delete);
        if (concurrentEmailTwo != null) userRepository.findByEmail(concurrentEmailTwo).ifPresent(userRepository::delete);
        userRepository.findByEmail(PHONE_USER_EMAIL).ifPresent(userRepository::delete);
        userRepository.findByEmail(LEGACY_EMAIL_ONE).ifPresent(userRepository::delete);
        userRepository.findByEmail(LEGACY_EMAIL_TWO).ifPresent(userRepository::delete);
        userRepository.findByEmail(ORDER_ADMIN_EMAIL).ifPresent(userRepository::delete);
        userRepository.findByEmail(ORDER_CUSTOMER_EMAIL).ifPresent(userRepository::delete);
        userRepository.findByEmail(ORDER_LEGACY_CUSTOMER_EMAIL).ifPresent(userRepository::delete);
        userRepository.findByEmail(ADDRESS_OWNER_EMAIL).ifPresent(userRepository::delete);
        userRepository.findByEmail(ADDRESS_OTHER_EMAIL).ifPresent(userRepository::delete);
    }

    private void removeAddresses(String email) {
        userRepository.findByEmail(email).ifPresent(user -> addressRepository.deleteAllByUser_Id(user.getId()));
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
        mockMvc.perform(get("/api/orders/admin")
                        .header("Authorization", "Bearer " + token))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
        mockMvc.perform(get("/api/orders/admin/page")
                        .header("Authorization", "Bearer " + token))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
        mockMvc.perform(get("/api/admin/toppings")
                        .header("Authorization", "Bearer " + token))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
        mockMvc.perform(get("/api/admin/products/1/sizes")
                        .header("Authorization", "Bearer " + token))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
    }

    @Test
    void profileFieldsAndMemberCodesAreReturnedAndUnique() throws Exception {
        User owner = authService.register(register(ADDRESS_OWNER_EMAIL, null));
        User other = authService.register(register(ADDRESS_OTHER_EMAIL, null));
        assertNotNull(owner.getMemberCode());
        assertNotEquals(owner.getMemberCode(), other.getMemberCode());

        String response = mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/users/me")
                        .header("Authorization", "Bearer " + jwtService.generateToken(owner))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Mộc Miên","birthday":"1998-04-12","gender":"FEMALE","avatarUrl":"https://example.test/avatar.png"}
                                """))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andReturn().getResponse().getContentAsString();
        var json = JsonMapper.builder().build().readTree(response);
        assertEquals("1998-04-12", json.get("birthday").asText());
        assertEquals("FEMALE", json.get("gender").asText());
        assertEquals("Mộc Miên", json.get("name").asText());
        assertEquals(owner.getMemberCode(), json.get("memberCode").asText());
    }

    @Test
    void addressCrudDefaultsOwnershipVietnameseAndPhoneValidation() throws Exception {
        User owner = authService.register(register(ADDRESS_OWNER_EMAIL, null));
        User other = authService.register(register(ADDRESS_OTHER_EMAIL, null));
        String ownerToken = jwtService.generateToken(owner);
        String otherToken = jwtService.generateToken(other);
        String firstBody = """
                {"label":"HOME","receiverName":"Nguyễn Thị Mai","receiverPhone":"+84912345678","street":"12 Đường Lê Lợi","ward":"Phường Bến Nghé","district":"Quận 1","province":"Thành phố Hồ Chí Minh","detail":"Tầng 2","latitude":10.7769,"longitude":106.7009}
                """;

        String firstResponse = mockMvc.perform(post("/api/me/addresses")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(firstBody))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isCreated())
                .andReturn().getResponse().getContentAsString();
        var first = JsonMapper.builder().build().readTree(firstResponse);
        long firstId = first.get("id").asLong();
        assertEquals("0912345678", first.get("receiverPhone").asText());
        assertEquals("Phường Bến Nghé", first.get("ward").asText());
        assertTrue(first.get("isDefault").asBoolean());

        String secondResponse = mockMvc.perform(post("/api/me/addresses")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"label":"WORK","receiverName":"Nguyễn Thị Mai","receiverPhone":"0900000000","street":"1 Lý Tự Trọng","ward":"Bến Nghé","district":"Quận 1","province":"TP Hồ Chí Minh","isDefault":true}
                                """))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long secondId = JsonMapper.builder().build().readTree(secondResponse).get("id").asLong();
        mockMvc.perform(get("/api/me/addresses").header("Authorization", "Bearer " + ownerToken))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$[?(@.isDefault == true)]").exists());

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/me/addresses/{id}/default", firstId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.isDefault").value(true));
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/me/addresses/{id}", firstId)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(firstBody))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/me/addresses/{id}/default", firstId)
                        .header("Authorization", "Bearer " + jwtService.generateToken(other)))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isNotFound());
        mockMvc.perform(post("/api/me/addresses").header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"label":"HOME","receiverName":"Name","receiverPhone":"123","street":"Street","ward":"Ward","district":"District","province":"Province"}
                                """))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isBadRequest());
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/me/addresses/{id}", secondId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isNoContent());
    }

    @Test
    void concurrentDefaultAddressWritesLeaveAtMostOneDefault() throws Exception {
        User owner = authService.register(register(ADDRESS_OWNER_EMAIL, null));
        var authentication = new UsernamePasswordAuthenticationToken(owner.getEmail(), null,
                List.of(new SimpleGrantedAuthority("ROLE_USER")));
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<?> first = executor.submit(() -> {
                start.await();
                addressService.create(authentication, address("HOME", "10 Đinh Tiên Hoàng"));
                return null;
            });
            Future<?> second = executor.submit(() -> {
                start.await();
                addressService.create(authentication, address("WORK", "20 Nguyễn Huệ"));
                return null;
            });
            start.countDown();
            first.get(20, TimeUnit.SECONDS);
            second.get(20, TimeUnit.SECONDS);
            long defaults = addressService.getAddresses(authentication).stream()
                    .filter(item -> Boolean.TRUE.equals(item.isDefault())).count();
            assertEquals(1, defaults);
        } finally {
            executor.shutdownNow();
        }
    }

    private static AddressRequest address(String label, String street) {
        return new AddressRequest(label, null, "Nguyễn Văn An", "0901234567", street,
                "Phường Bến Nghé", "Quận 1", "Thành phố Hồ Chí Minh", "",
                new BigDecimal("10.7769000"), new BigDecimal("106.7009000"), true);
    }

    @Test
    void adminOrderListAndPageIncludeCustomerPhoneWithoutNPlusOne() throws Exception {
        User admin = userRepository.saveAndFlush(User.builder()
                .name("Order Admin").email(ORDER_ADMIN_EMAIL).phone(null)
                .password(passwordEncoder.encode(TEST_PASSWORD)).role(Role.ADMIN).build());
        User withPhone = userRepository.saveAndFlush(User.builder()
                .name("Phone Customer").email(ORDER_CUSTOMER_EMAIL).phone("0912345678")
                .password("encoded-test-password").role(Role.USER).build());
        User withoutPhone = userRepository.saveAndFlush(User.builder()
                .name("Legacy Customer").email(ORDER_LEGACY_CUSTOMER_EMAIL).phone(null)
                .password("encoded-test-password").role(Role.USER).build());
        orderRepository.saveAndFlush(new Order(withPhone));
        orderRepository.saveAndFlush(new Order(withoutPhone));

        String loginResponse = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"identifier":"orders-admin-integration@example.test","password":"IntegrationPassword123"}
                                """))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = JsonMapper.builder().build().readTree(loginResponse).get("token").asText();

        var statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
        String listJson = mockMvc.perform(get("/api/orders/admin")
                        .header("Authorization", "Bearer " + token))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andReturn().getResponse().getContentAsString();
        var list = JsonMapper.builder().build().readTree(listJson);
        assertEquals(2, list.size());
        assertOrderCustomer(list, ORDER_CUSTOMER_EMAIL, "0912345678");
        assertOrderCustomer(list, ORDER_LEGACY_CUSTOMER_EMAIL, null);
        assertTrue(statistics.getPrepareStatementCount() <= 2,
                "admin order list must load users and details in bounded queries");

        statistics.clear();
        String pageJson = mockMvc.perform(get("/api/orders/admin/page?page=0&size=20&sortBy=createdAt&direction=desc")
                        .header("Authorization", "Bearer " + token))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andReturn().getResponse().getContentAsString();
        var page = JsonMapper.builder().build().readTree(pageJson);
        assertEquals(2, page.get("totalElements").asInt());
        var content = page.get("content");

        // Verify timestamps include +07:00 offset
        String createdAtFirst = content.get(0).get("createdAt").asText();
        assertTrue(createdAtFirst.contains("+07:00"),
            "createdAt must contain +07:00 offset: " + createdAtFirst);

        // Verify updatedAt, reviewedAt, paymentConfirmedAt also have offset
        String updatedAtFirst = content.get(0).get("updatedAt").asText();
        assertTrue(updatedAtFirst.contains("+07:00"),
            "updatedAt must contain +07:00 offset: " + updatedAtFirst);

        // Verify null timestamps don't break serialization
        var nullReviewedAt = content.get(0).get("reviewedAt");
        assertTrue(nullReviewedAt.isNull() || nullReviewedAt.asText().contains("+07:00"),
            "reviewedAt must be null or contain +07:00");

        assertOrderCustomer(content, ORDER_CUSTOMER_EMAIL, "0912345678");
        assertOrderCustomer(content, ORDER_LEGACY_CUSTOMER_EMAIL, null);
        assertTrue(statistics.getPrepareStatementCount() <= 4,
                "admin order page must use count, page and one batched details query");
        assertEquals("Order Admin", admin.getName());
    }

    private static void assertOrderCustomer(com.fasterxml.jackson.databind.JsonNode orders,
                                            String email, String expectedPhone) {
        var order = java.util.stream.StreamSupport.stream(orders.spliterator(), false)
                .filter(item -> email.equals(item.get("customerEmail").asText()))
                .findFirst().orElseThrow();
        if (expectedPhone == null) assertTrue(order.get("customerPhone").isNull());
        else assertEquals(expectedPhone, order.get("customerPhone").asText());
        assertTrue(order.has("id"));
        assertTrue(order.has("userId"));
        assertTrue(order.has("customerName"));
        assertTrue(order.has("status"));
        assertTrue(order.has("totalAmount"));
        assertTrue(order.has("createdAt"));
        assertTrue(order.has("items"));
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

    @Test
    void orderTimestampsSerializeWithCorrectTimeZoneOffset() throws Exception {
        // Regression test: API wall-clock value, offset, and instant must agree under any JVM zone.

        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String adminEmail = "tz-admin-" + suffix + "@test";
        String customerEmail = "tz-customer-" + suffix + "@test";

        RegisterRequest adminReq = new RegisterRequest();
        adminReq.setName("Admin");
        adminReq.setEmail(adminEmail);
        adminReq.setPhone("0901234567");
        adminReq.setPassword(TEST_PASSWORD);
        authService.register(adminReq);

        User admin = userRepository.findByEmail(adminEmail).orElseThrow();
        admin.setRole(Role.ADMIN);
        userRepository.saveAndFlush(admin);

        RegisterRequest custReq = new RegisterRequest();
        custReq.setName("Customer");
        custReq.setEmail(customerEmail);
        custReq.setPhone("0902234567");
        custReq.setPassword(TEST_PASSWORD);
        authService.register(custReq);

        User customer = userRepository.findByEmail(customerEmail).orElseThrow();

        String token = jwtService.generateToken(admin);

        // Create new order
        Order order = new Order(customer);
        order.setCustomerName("Test Customer");
        order.setCustomerPhone("0902234567");
        order.setStatus("COMPLETED");
        order.setTotalAmount(new BigDecimal("99.99"));
        order.setSubtotal(new BigDecimal("99.99"));
        Instant beforeCreate = Instant.now();
        orderRepository.saveAndFlush(order);
        Instant afterCreate = Instant.now();

        // Fetch via API (uses actual Spring Boot ObjectMapper, not custom one)
        String response = mockMvc.perform(get("/api/orders/admin/page?page=0&size=20&sortBy=createdAt&direction=desc")
                .header("Authorization", "Bearer " + token))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                .andReturn().getResponse().getContentAsString();

        var page = JsonMapper.builder().build().readTree(response);
        var orders = page.get("content");

        // Find our order
        var testOrder = java.util.stream.StreamSupport.stream(orders.spliterator(), false)
                .filter(o -> o.get("id").asLong() == order.getId())
                .findFirst()
                .orElseThrow(() -> new AssertionError("Order not found in response"));

        // Verify both the wall-clock value and its offset preserve the creation instant.
        String createdAt = testOrder.get("createdAt").asText();
        OffsetDateTime createdAtValue = OffsetDateTime.parse(createdAt);
        assertEquals(ZoneOffset.ofHours(7), createdAtValue.getOffset(),
                "createdAt must be serialized with Vietnam's +07:00 offset: " + createdAt);
        assertFalse(createdAtValue.toInstant().isBefore(beforeCreate.minusSeconds(1)),
                "createdAt instant predates order creation: " + createdAt);
        assertFalse(createdAtValue.toInstant().isAfter(afterCreate.plusSeconds(1)),
                "createdAt instant is later than order creation: " + createdAt);
        assertEquals(createdAtValue.toInstant().atOffset(ZoneOffset.ofHours(7)).toLocalDateTime(),
                createdAtValue.toLocalDateTime(), "createdAt wall-clock hour must match its instant at +07:00");

        String updatedAt = testOrder.get("updatedAt").asText();
        OffsetDateTime updatedAtValue = OffsetDateTime.parse(updatedAt);
        assertEquals(ZoneOffset.ofHours(7), updatedAtValue.getOffset(),
                "updatedAt must be serialized with Vietnam's +07:00 offset: " + updatedAt);
        assertEquals(createdAtValue.toInstant(), updatedAtValue.toInstant(),
                "new orders must initially have matching createdAt and updatedAt instants");
        System.out.println("TIMEZONE_REGRESSION_JSON={\"createdAt\":\"" + createdAt
                + "\",\"updatedAt\":\"" + updatedAt + "\"}");
    }

    private static String createTestJwtKey() {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }
}
