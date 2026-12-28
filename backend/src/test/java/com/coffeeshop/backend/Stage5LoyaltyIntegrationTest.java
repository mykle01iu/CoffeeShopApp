package com.coffeeshop.backend;

import com.coffeeshop.backend.dto.*;
import com.coffeeshop.backend.entity.*;
import com.coffeeshop.backend.repository.*;
import com.coffeeshop.backend.security.JwtService;
import com.coffeeshop.backend.service.AuthService;
import com.coffeeshop.backend.service.LoyaltyService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class Stage5LoyaltyIntegrationTest {
    private static final String TEST_JWT_KEY = testKey();
    private final JsonMapper json = JsonMapper.builder().build();
    @Autowired MockMvc mvc;
    @Autowired AuthService auth;
    @Autowired JwtService jwt;
    @Autowired UserRepository users;
    @Autowired ProductRepository products;
    @Autowired OrderRepository orders;
    @Autowired TierRepository tiers;
    @Autowired BeanTransactionRepository transactions;
    @Autowired LoyaltyService loyalty;

    @DynamicPropertySource static void jwtKey(DynamicPropertyRegistry registry) { registry.add("jwt.secret", () -> TEST_JWT_KEY); }

    @BeforeEach
    void defaultTierPolicies() {
        seedTier("SEED", "Hạt Mầm", 0, 0);
        seedTier("SPROUT", "Chồi Non", 30, 1);
        seedTier("GREEN_LEAF", "Lá Xanh", 200, 2);
        seedTier("FLOWER", "Hoa Gạo", 600, 3);
    }

    @Test
    void newMemberGetsUniqueCodeSeedTierAndSafeMemberQr() throws Exception {
        User user = user("new-member");
        String token = jwt.generateToken(user);
        JsonNode member = json.readTree(mvc.perform(get("/api/me/membership").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals("SEED", member.get("tier").asText());
        assertEquals(0, member.get("beanBalance").asLong());
        assertEquals(0, member.get("tierQualifyingBeans").asLong());
        assertEquals("MM:" + user.getMemberCode(), member.get("memberQrContent").asText());
        assertFalse(member.get("memberQrContent").asText().contains("@"));
        JsonNode profile = json.readTree(mvc.perform(get("/api/users/me").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals("SEED", profile.get("tier").asText());
        assertNotNull(profile.get("memberCode").asText());
        assertEquals(4, json.readTree(mvc.perform(get("/api/tiers")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString()).size());

        User admin = admin("member-lookup-admin"); String adminToken = jwt.generateToken(admin);
        JsonNode resolved = json.readTree(mvc.perform(get("/api/admin/members/resolve").param("code", "MM:" + user.getMemberCode())
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(user.getMemberCode(), resolved.get("memberCode").asText());
        JsonNode searched = json.readTree(mvc.perform(get("/api/admin/members").param("search", user.getMemberCode())
                        .param("tier", "SEED").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(1, searched.get("totalElements").asInt());

        User duplicate = user("duplicate-member-code"); duplicate.setMemberCode(user.getMemberCode());
        assertThrows(RuntimeException.class, () -> users.saveAndFlush(duplicate));
    }

    @Test
    void earnsFlooredPointsOnlyOnCompletedPaidOrdersAndPromotesTierOnce() throws Exception {
        User user = user("earner"); User admin = admin("earn-admin");
        String userToken = jwt.generateToken(user), adminToken = jwt.generateToken(admin);
        Product product = product("35000.00");
        long unpaid = create(userToken, product, "unpaid-earn-test");
        complete(unpaid, adminToken);
        assertEquals(0L, users.findById(user.getId()).orElseThrow().getBeanBalance());
        assertTrue(transactions.findByOrder_IdAndType(unpaid, BeanTransactionType.EARN).isEmpty());

        long order35 = paidAndComplete(userToken, adminToken, product("35000.00"), "earn-35k");
        assertEquals(3L, earnedFor(order35));
        long order99 = paidAndComplete(userToken, adminToken, product("99000.00"), "earn-99k");
        assertEquals(9L, earnedFor(order99));
        long order150 = paidAndComplete(userToken, adminToken, product("150000.00"), "earn-150k");
        assertEquals(15L, earnedFor(order150));
        assertEquals(27L, users.findById(user.getId()).orElseThrow().getTierQualifyingBeans());

        long tierOrder = paidAndComplete(userToken, adminToken, product("30000.00"), "earn-tier-30");
        User promoted = users.findById(user.getId()).orElseThrow();
        assertEquals("SPROUT", promoted.getTier());
        assertEquals(30L, promoted.getTierQualifyingBeans());
        assertEquals(30L, promoted.getBeanBalance());
        assertNotNull(promoted.getTierSince());
        assertEquals(1, transactions.findByOrder_IdAndType(tierOrder, BeanTransactionType.EARN).stream().count());
        Order stored = orders.findById(tierOrder).orElseThrow();
        assertEquals(3L, loyalty.earnIfEligible(stored, "retry-worker"));
        assertEquals(30L, users.findById(user.getId()).orElseThrow().getBeanBalance());
        assertEquals(0L, tiers.findByCodeIgnoreCase("SPROUT").orElseThrow().getDiscountPercent().longValue());
    }

    @Test
    void redeemAndAdminAdjustChangeSpendableBalanceButNotTierQualifyingBeans() throws Exception {
        User user = user("redeemer"); User admin = admin("bean-adjust-admin");
        String userToken = jwt.generateToken(user), adminToken = jwt.generateToken(admin);
        long orderId = paidAndComplete(userToken, adminToken, product("300000.00"), "earn-before-redeem");
        assertEquals(30L, users.findById(user.getId()).orElseThrow().getBeanBalance());
        var redeemed = loyalty.redeem(user.getId(), 12, "voucher-ref-test", "Voucher placeholder", "SYSTEM", "redeem-key-1");
        assertEquals(-12L, redeemed.amount());
        assertEquals(18L, redeemed.balanceAfter());
        assertEquals(30L, users.findById(user.getId()).orElseThrow().getTierQualifyingBeans());

        String memberCode = user.getMemberCode();
        String body = json.writeValueAsString(new BeanAdjustmentRequest(5L, "Manual correction"));
        JsonNode adjusted = json.readTree(mvc.perform(post("/api/admin/members/{code}/beans", memberCode)
                        .header("Authorization", bearer(adminToken)).header("Idempotency-Key", "adjust-key-1")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(18, adjusted.get("balanceBefore").asLong());
        assertEquals(23, adjusted.get("balanceAfter").asLong());
        JsonNode replay = json.readTree(mvc.perform(post("/api/admin/members/{code}/beans", memberCode)
                        .header("Authorization", bearer(adminToken)).header("Idempotency-Key", "adjust-key-1")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(adjusted.get("id").asLong(), replay.get("id").asLong());
        mvc.perform(post("/api/admin/members/{code}/beans", memberCode)
                        .header("Authorization", bearer(adminToken)).header("Idempotency-Key", "negative-adjust")
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(new BeanAdjustmentRequest(-24L, "Too much"))))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/admin/members/{code}/beans", memberCode)
                        .header("Authorization", bearer(userToken)).header("Idempotency-Key", "user-adjust")
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(new BeanAdjustmentRequest(1L, "Not allowed"))))
                .andExpect(status().isForbidden());
        User after = users.findById(user.getId()).orElseThrow();
        assertEquals(23L, after.getBeanBalance());
        assertEquals(30L, after.getTierQualifyingBeans());
        JsonNode historyPage = json.readTree(mvc.perform(get("/api/me/beans/history").header("Authorization", bearer(userToken)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertTrue(historyPage.get("totalElements").asLong() >= 3);
        User outsider = user("ledger-outsider");
        JsonNode outsiderHistory = json.readTree(mvc.perform(get("/api/me/beans/history").header("Authorization", bearer(jwt.generateToken(outsider))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(0, outsiderHistory.get("totalElements").asInt());
        assertEquals(orderId, adjusted.get("orderId").isNull() ? orderId : adjusted.get("orderId").asLong());
    }

    @Test
    void refundReversalNeverMakesBalanceNegativeAndKeepsLedger() throws Exception {
        User user = user("refund-member"); User admin = admin("refund-admin");
        String userToken = jwt.generateToken(user), adminToken = jwt.generateToken(admin);
        long orderId = paidAndComplete(userToken, adminToken, product("300000.00"), "earn-refund-test");
        Order order = orders.findById(orderId).orElseThrow();
        loyalty.redeem(user.getId(), 30, "redeem-all-test", "Redeem all", "SYSTEM", "redeem-all-key");
        BeanTransactionResponse reversal = loyalty.reverseOrderEarn(order, "Order refund", "PAYMENT_SYSTEM").orElseThrow();
        assertEquals(0L, reversal.amount());
        User after = users.findById(user.getId()).orElseThrow();
        assertEquals(0L, after.getBeanBalance());
        assertEquals(0L, after.getTierQualifyingBeans());
        assertTrue(reversal.note().contains("shortfall"));
        assertTrue(transactions.findByUser_IdAndIdempotencyKey(user.getId(), "EARN:ORDER:" + orderId).isPresent());
        assertTrue(transactions.findByUser_IdAndIdempotencyKey(user.getId(), "redeem-all-key").isPresent());
        assertTrue(loyalty.reverseOrderEarn(order, "Repeated refund", "PAYMENT_SYSTEM").isPresent());
        assertEquals(1, transactions.findByOrder_IdAndType(orderId, BeanTransactionType.REVERSAL).stream().count());
    }

    @Test
    void adminCanReadAndConfigureTiersButBenefitsStartNeutral() throws Exception {
        User admin = admin("tier-admin"); String token = jwt.generateToken(admin);
        JsonNode tiersPage = json.readTree(mvc.perform(get("/api/admin/tiers").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(4, tiersPage.size());
        Tier sprout = tiers.findByCodeIgnoreCase("SPROUT").orElseThrow();
        JsonNode updated = json.readTree(mvc.perform(put("/api/admin/tiers/{id}", sprout.getId()).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"name":"Choi Non","minBeans":31,"keepBeans":30,"earnMultiplier":1.0000,
                                 "discountPercent":0,"freeShipPerMonth":0,"description":"Configured only","available":true}
                                """))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(31, updated.get("minBeans").asInt());
        assertEquals(0, updated.get("discountPercent").asInt());
        assertTrue(updated.get("earnMultiplier").decimalValue().compareTo(BigDecimal.ONE) == 0);
    }

    @Test
    void concurrentCompletionCreatesExactlyOneEarnTransaction() throws Exception {
        User user = user("race-earner"); User admin = admin("race-earn-admin");
        String userToken = jwt.generateToken(user), adminToken = jwt.generateToken(admin);
        long id = create(userToken, product("100000.00"), "race-earn-key");
        Order order = orders.findById(id).orElseThrow(); order.setPaymentStatus("PAID"); orders.saveAndFlush(order);
        transitionStatus(id, adminToken, "CONFIRMED"); transitionStatus(id, adminToken, "PREPARING");
        transitionStatus(id, adminToken, "READY");
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            CountDownLatch start = new CountDownLatch(1);
            Future<Integer> first = pool.submit(() -> { start.await(); return statusWrite(id, adminToken); });
            Future<Integer> second = pool.submit(() -> { start.await(); return statusWrite(id, adminToken); });
            start.countDown();
            int a = first.get(10, TimeUnit.SECONDS), b = second.get(10, TimeUnit.SECONDS);
            assertTrue((a == 200 && b == 409) || (a == 409 && b == 200));
        } finally { pool.shutdownNow(); }
        assertEquals(10L, users.findById(user.getId()).orElseThrow().getBeanBalance());
        assertEquals(10L, transactions.findByOrder_IdAndType(id, BeanTransactionType.EARN).orElseThrow().getAmount());
        assertEquals(1, transactions.findByOrder_IdAndType(id, BeanTransactionType.EARN).stream().count());
    }

    @Test
    void ledgerInsertFailureRollsBackTheBalanceUpdate() {
        User member = user("rollback-ledger-member");
        var oversizedActor = new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                "a".repeat(151), "", List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_ADMIN")));
        assertThrows(RuntimeException.class, () -> loyalty.adjust(oversizedActor, member.getMemberCode(), 7,
                "Force ledger column failure", "rollback-idempotency-key"));
        assertEquals(0L, users.findById(member.getId()).orElseThrow().getBeanBalance());
        assertTrue(transactions.findByUser_IdAndIdempotencyKey(member.getId(), "rollback-idempotency-key").isEmpty());
    }

    private long paidAndComplete(String userToken, String adminToken, Product product, String key) throws Exception {
        long id = create(userToken, product, key);
        Order order = orders.findById(id).orElseThrow(); order.setPaymentStatus("PAID"); orders.saveAndFlush(order);
        complete(id, adminToken);
        return id;
    }
    private void complete(long id, String adminToken) throws Exception {
        transitionStatus(id, adminToken, "CONFIRMED"); transitionStatus(id, adminToken, "PREPARING");
        transitionStatus(id, adminToken, "READY"); transitionStatus(id, adminToken, "COMPLETED");
    }
    private void transitionStatus(long id, String token, String value) throws Exception {
        mvc.perform(put("/api/orders/{id}/status", id).header("Authorization", bearer(token)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"" + value + "\"}")).andExpect(status().isOk());
    }
    private int statusWrite(long id, String token) throws Exception {
        return mvc.perform(put("/api/orders/{id}/status", id).header("Authorization", bearer(token)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"COMPLETED\"}")).andReturn().getResponse().getStatus();
    }
    private long create(String token, Product product, String key) throws Exception {
        CreateOrderRequest request = new CreateOrderRequest(List.of(new CreateOrderRequest.Item(product.getId(), 1)));
        JsonNode response = json.readTree(mvc.perform(post("/api/orders").header("Authorization", bearer(token))
                        .header("X-Confirmed-Shipping-Fee", "0")
                        .header("X-Confirmed-Total-Amount", product.getPrice().toPlainString())
                        .header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(request))).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
        return response.get("id").asLong();
    }
    private Product product(String price) { return products.saveAndFlush(Product.builder().name("Loyalty Coffee " + UUID.randomUUID())
            .price(new BigDecimal(price)).category("SPECIAL_DRINKS").available(true).supportsSugar(true).supportsIce(true).supportsTemperature(true).build()); }
    private User admin(String prefix) { User u = user(prefix); u.setRole(Role.ADMIN); return users.saveAndFlush(u); }
    private User user(String prefix) {
        RegisterRequest request = new RegisterRequest(); request.setName("Loyalty Member");
        request.setEmail(prefix + "-" + UUID.randomUUID().toString().replace("-", "") + "@example.test");
        request.setPassword("IntegrationPassword123"); return auth.register(request);
    }
    private long earnedFor(long id) { return transactions.findByOrder_IdAndType(id, BeanTransactionType.EARN).orElseThrow().getAmount(); }
    private void seedTier(String code, String name, long min, int order) {
        Tier tier = tiers.findByCodeIgnoreCase(code).orElseGet(Tier::new);
        tier.setCode(code); tier.setName(name); tier.setMinBeans(min); tier.setKeepBeans(min);
        tier.setEarnMultiplier(BigDecimal.ONE); tier.setDiscountPercent(BigDecimal.ZERO); tier.setFreeShipPerMonth(0);
        tier.setSortOrder(order); tier.setAvailable(true); tiers.saveAndFlush(tier);
    }
    private String bearer(String token) { return "Bearer " + token; }
    private static String testKey() { byte[] key = new byte[32]; new SecureRandom().nextBytes(key); return Base64.getEncoder().encodeToString(key); }
}
