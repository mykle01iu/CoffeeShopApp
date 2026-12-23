package com.coffeeshop.backend;

import com.coffeeshop.backend.dto.RegisterRequest;
import com.coffeeshop.backend.entity.*;
import com.coffeeshop.backend.repository.*;
import com.coffeeshop.backend.security.JwtService;
import com.coffeeshop.backend.service.AuthService;
import com.coffeeshop.backend.service.LoyaltyService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWYwMTIzNDU2Nzg5YWJjZGVm"})
@AutoConfigureMockMvc
class ReviewLoyaltyIntegrationTest {
    private final JsonMapper json = JsonMapper.builder().build();
    @Autowired MockMvc mvc;
    @Autowired AuthService auth;
    @Autowired JwtService jwt;
    @Autowired UserRepository users;
    @Autowired ProductRepository products;
    @Autowired OrderRepository orders;
    @Autowired BeanTransactionRepository ledger;
    @Autowired TierRepository tiers;
    @Autowired LoyaltyService loyalty;

    @BeforeEach
    void seedDefaultTier() {
        if (tiers.findByCodeIgnoreCase("SEED").isEmpty()) {
            tiers.saveAndFlush(Tier.builder().code("SEED").name("Seed").minBeans(0L).keepBeans(0L)
                    .earnMultiplier(BigDecimal.ONE).discountPercent(BigDecimal.ZERO).freeShipPerMonth(0)
                    .sortOrder(0).available(true).build());
        }
    }

    @Test
    void firstValidReviewAwardsTwoBeansAndUpdatesMembershipAndHistoryOnlyOnce() throws Exception {
        User user = user("review-award");
        Order order = completedOrder(user, product("Mocha"), product("Gấm"));
        String token = jwt.generateToken(user);
        JsonNode result = review(token, order.getId(), 5, 200);
        assertEquals(2, result.get("beansAwarded").asLong());
        assertEquals(2, users.findById(user.getId()).orElseThrow().getBeanBalance());
        assertEquals(0, users.findById(user.getId()).orElseThrow().getTierQualifyingBeans());
        BeanTransaction tx = ledger.findByOrder_IdAndType(order.getId(), BeanTransactionType.EARN).orElseThrow();
        assertEquals(2, tx.getAmount());
        assertEquals(String.valueOf(order.getId()), tx.getReferenceId());
        assertEquals("EARN:REVIEW:ORDER:" + order.getId(), tx.getIdempotencyKey());
        review(token, order.getId(), 4, 409);
        assertEquals(2, users.findById(user.getId()).orElseThrow().getBeanBalance());
        JsonNode membership = json.readTree(mvc.perform(get("/api/me/membership").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(2, membership.get("beanBalance").asLong());
        JsonNode history = json.readTree(mvc.perform(get("/api/me/beans/history").header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(order.getId(), history.get("content").get(0).get("orderId").asLong());
        assertTrue(history.get("content").toString().contains("\"amount\":2"));
    }

    @Test
    void unfinishedAndForeignOrdersCannotBeReviewedOrRewarded() throws Exception {
        User owner = user("review-owner");
        User other = user("review-other");
        Order unfinished = order(owner, false, product("Pending coffee"));
        Order completed = completedOrder(owner, product("Done coffee"));
        assertEquals(409, reviewStatus(jwt.generateToken(owner), unfinished.getId()));
        assertEquals(404, reviewStatus(jwt.generateToken(other), completed.getId()));
        assertEquals(0, users.findById(owner.getId()).orElseThrow().getBeanBalance());
        assertTrue(ledger.findByOrder_IdAndType(completed.getId(), BeanTransactionType.EARN).isEmpty());
    }

    @Test
    void concurrentFirstReviewsProduceOneLedgerEntryAndTwoBeans() throws Exception {
        User user = user("review-race");
        Order order = completedOrder(user, product("Race coffee"));
        String token = jwt.generateToken(user);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Integer> one = pool.submit(() -> { start.await(); return reviewStatus(token, order.getId()); });
            Future<Integer> two = pool.submit(() -> { start.await(); return reviewStatus(token, order.getId()); });
            start.countDown();
            int a = one.get();
            int b = two.get();
            assertTrue((a == 200 && b == 409) || (a == 409 && b == 200), a + "," + b);
        } finally { pool.shutdownNow(); }
        assertEquals(2, users.findById(user.getId()).orElseThrow().getBeanBalance());
        assertEquals(1, ledger.findAll().stream().filter(t -> order.getId().equals(t.getOrder() == null ? null : t.getOrder().getId())
                && ("EARN:REVIEW:ORDER:" + order.getId()).equals(t.getIdempotencyKey())).count());
    }

    @Test
    void concurrentReviewAndVoucherRedeemPreserveBeanBalance() throws Exception {
        User user = user("review-redeem-race");
        user.setBeanBalance(10L);
        users.saveAndFlush(user);
        Order order = completedOrder(user, product("Redeem race coffee"));
        String token = jwt.generateToken(user);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Integer> review = pool.submit(() -> { start.await(); return reviewStatus(token, order.getId()); });
            Future<?> redeem = pool.submit(() -> {
                start.await();
                return loyalty.redeem(user.getId(), 3, "VOUCHER:RACE", "Race test", "test",
                        "REDEEM:REVIEW-RACE:" + order.getId());
            });
            start.countDown();
            assertEquals(200, review.get());
            redeem.get();
        } finally { pool.shutdownNow(); }
        assertEquals(9, users.findById(user.getId()).orElseThrow().getBeanBalance());
        assertTrue(ledger.findByUser_IdAndIdempotencyKey(user.getId(),
                "EARN:REVIEW:ORDER:" + order.getId()).isPresent());
        assertTrue(ledger.findByUser_IdAndIdempotencyKey(user.getId(),
                "REDEEM:REVIEW-RACE:" + order.getId()).isPresent());
    }

    @Test
    void concurrentReviewAndOrderEarnPreserveBothBeanAwards() throws Exception {
        User user = user("review-earn-race");
        user.setBeanBalance(5L);
        users.saveAndFlush(user);
        Order reviewOrder = completedOrder(user, product("Review earn coffee"));
        Order paidOrder = completedOrder(user, product("Earn race coffee"));
        paidOrder.setPaymentStatus("PAID");
        paidOrder.setSubtotal(new BigDecimal("30000.00"));
        paidOrder.setTotalAmount(new BigDecimal("30000.00"));
        orders.saveAndFlush(paidOrder);
        String token = jwt.generateToken(user);
        Order orderForEarn = orders.findById(paidOrder.getId()).orElseThrow();
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Integer> review = pool.submit(() -> { start.await(); return reviewStatus(token, reviewOrder.getId()); });
            Future<Long> earn = pool.submit(() -> { start.await(); return loyalty.earnIfEligible(orderForEarn, "test"); });
            start.countDown();
            assertEquals(200, review.get());
            assertEquals(3L, earn.get());
        } finally { pool.shutdownNow(); }
        User updated = users.findById(user.getId()).orElseThrow();
        assertEquals(10, updated.getBeanBalance());
        assertEquals(3, updated.getTierQualifyingBeans());
    }

    @Test
    void productReviewSummaryUsesEachDistinctProductOnceWithoutCustomerContacts() throws Exception {
        User user = user("review-products");
        Product g = product("Gấm");
        Product other = product("Trà sen");
        Order order = completedOrder(user, g, g, other);
        review(jwt.generateToken(user), order.getId(), 4, 200);
        for (Product p : List.of(g, other)) {
            JsonNode summary = json.readTree(mvc.perform(get("/api/products/{id}/reviews", p.getId()))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
            assertEquals(1, summary.get("reviewCount").asLong());
            assertEquals(4.0, summary.get("averageRating").asDouble());
            assertEquals(1, summary.get("reviews").size());
            assertFalse(summary.toString().contains(user.getEmail()));
            if (user.getPhone() != null) assertFalse(summary.toString().contains(user.getPhone()));
        }
    }

    @Test
    void productAverageWeightsEachReviewedOrderOnceEvenWithRepeatedProductLines() throws Exception {
        Product p = product("Duplicate line coffee");
        User firstUser = user("review-average-one");
        User secondUser = user("review-average-two");
        Order first = completedOrder(firstUser, p, p);
        Order second = completedOrder(secondUser, p);
        review(jwt.generateToken(firstUser), first.getId(), 2, 200);
        review(jwt.generateToken(secondUser), second.getId(), 4, 200);
        JsonNode summary = json.readTree(mvc.perform(get("/api/products/{id}/reviews", p.getId()).param("size", "1"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(2, summary.get("reviewCount").asLong());
        assertEquals(3.0, summary.get("averageRating").asDouble());
        assertEquals(1, summary.get("reviews").size());
        JsonNode secondPage = json.readTree(mvc.perform(get("/api/products/{id}/reviews", p.getId())
                        .param("page", "1").param("size", "1"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(1, secondPage.get("reviews").size());
        assertNotEquals(summary.get("reviews").get(0).get("orderId").asLong(),
                secondPage.get("reviews").get(0).get("orderId").asLong());
    }

    private JsonNode review(String token, Long orderId, int rating, int expectedStatus) throws Exception {
        var result = mvc.perform(post("/api/orders/my/{id}/review", orderId).header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content("{\"rating\":" + rating + ",\"comment\":\"Nice\"}"));
        String body = result.andExpect(status().is(expectedStatus)).andReturn().getResponse().getContentAsString();
        return body.isBlank() ? json.createObjectNode() : json.readTree(body);
    }

    private int reviewStatus(String token, Long orderId) throws Exception {
        return mvc.perform(post("/api/orders/my/{id}/review", orderId).header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content("{\"rating\":5}"))
                .andReturn().getResponse().getStatus();
    }

    private Order completedOrder(User user, Product... items) { return order(user, true, items); }
    private Order order(User user, boolean completed, Product... items) {
        Order order = new Order(user);
        if (completed) order.setStatus("COMPLETED");
        for (Product p : items) order.addDetail(new OrderDetail(p.getId(), p.getName(), p.getPrice(), 1));
        return orders.saveAndFlush(order);
    }
    private Product product(String name) {
        return products.saveAndFlush(Product.builder().name(name + "-" + UUID.randomUUID())
                .description("Test item").price(new BigDecimal("10000.00")).category("SPECIAL_DRINKS")
                .available(true).supportsSugar(true).supportsIce(true).supportsTemperature(true).build());
    }
    private User user(String prefix) {
        String suffix = UUID.randomUUID().toString().replace("-", "");
        RegisterRequest request = new RegisterRequest();
        request.setName("Review Customer"); request.setEmail(prefix + "-" + suffix + "@example.test");
        request.setPhone(null); request.setPassword("IntegrationPassword123");
        return auth.register(request);
    }
    private String bearer(String token) { return "Bearer " + token; }
}
