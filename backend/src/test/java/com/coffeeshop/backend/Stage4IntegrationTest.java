package com.coffeeshop.backend;

import com.coffeeshop.backend.dto.*;
import com.coffeeshop.backend.entity.*;
import com.coffeeshop.backend.repository.*;
import com.coffeeshop.backend.security.JwtService;
import com.coffeeshop.backend.service.AuthService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.json.JsonMapper;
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
class Stage4IntegrationTest {
    private static final String TEST_JWT_KEY = testKey();
    private final JsonMapper json = JsonMapper.builder().build();
    @Autowired MockMvc mvc;
    @Autowired AuthService auth;
    @Autowired JwtService jwt;
    @Autowired UserRepository users;
    @Autowired ProductRepository products;
    @Autowired StoreRepository stores;
    @Autowired CafeTableRepository tables;
    @Autowired AddressRepository addresses;
    @Autowired OrderRepository orders;
    @Autowired OrderStatusHistoryRepository history;

    @DynamicPropertySource static void jwtKey(DynamicPropertyRegistry registry) { registry.add("jwt.secret", () -> TEST_JWT_KEY); }

    @Test
    void adminManagesStoresAndTablesAndClientCanResolveOpaqueQr() throws Exception {
        User admin = user("stage4-admin"); admin.setRole(Role.ADMIN); admin = users.saveAndFlush(admin);
        String adminToken = jwt.generateToken(admin);
        JsonNode storeJson = json.readTree(mvc.perform(post("/api/admin/stores").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"code":"T-%s","name":"Cửa hàng Quận 1","address":"12 Lê Lợi",
                                 "phone":"+84912345678","openingTime":"07:00:00","closingTime":"22:00:00","isOpen":true,"available":true}
                                """.formatted(UUID.randomUUID().toString().substring(0, 8))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        long storeId = storeJson.get("id").asLong();
        assertEquals("0912345678", storeJson.get("phone").asText());
        JsonNode tableJson = json.readTree(mvc.perform(post("/api/admin/tables").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new CafeTableRequest(storeId, "A1", "Bàn cửa sổ", 4, true))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        String qr = tableJson.get("qrCode").asText();
        assertTrue(qr.matches("MM:TABLE:[A-F0-9]{32}"));
        assertEquals("AVAILABLE", tableJson.get("serviceStatus").asText());
        mvc.perform(post("/api/admin/tables").header("Authorization", bearer(adminToken)).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new CafeTableRequest(storeId, "A1", null, 2, true))))
                .andExpect(status().isConflict());
        JsonNode resolved = json.readTree(mvc.perform(get("/api/tables/resolve").param("code", qr))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(tableJson.get("id").asLong(), resolved.get("tableId").asLong());
        assertEquals(storeId, resolved.get("storeId").asLong());
        assertFalse(resolved.has("orders"));
        mvc.perform(get("/api/tables/resolve").param("code", "MM:TABLE:00000000000000000000000000000000"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/admin/tables").header("Authorization", bearer(jwt.generateToken(user("stage4-user")))))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/admin/tables/{id}", tableJson.get("id").asLong()).header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new CafeTableRequest(storeId, "A1", "Bàn cửa sổ", 4, false))))
                .andExpect(status().isOk());
        mvc.perform(get("/api/tables/resolve").param("code", qr)).andExpect(status().isConflict());
        mvc.perform(delete("/api/admin/tables/{id}", tableJson.get("id").asLong()).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/admin/stores/{id}", storeId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isNoContent());
    }

    @Test
    void dineInQrSupportsMultipleOrdersStateMachineAndHistoryRefreshesTable() throws Exception {
        User customer = user("stage4-customer");
        User admin = user("stage4-state-admin"); admin.setRole(Role.ADMIN); admin = users.saveAndFlush(admin);
        String customerToken = jwt.generateToken(customer), adminToken = jwt.generateToken(admin);
        Store store = store(); CafeTable table = table(store, "D1"); Product product = product();
        Store otherStore = store();
        CreateOrderRequest wrongStore = new CreateOrderRequest(List.of(new CreateOrderRequest.Item(product.getId(), 1)),
                "DINE_IN", null, null, otherStore.getId(), null, "CASH", null, table.getId(), null);
        mvc.perform(post("/api/orders").header("Authorization", bearer(customerToken)).header("Idempotency-Key", "wrong-store-key")
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(wrongStore)))
                .andExpect(status().isBadRequest());
        CreateOrderRequest request = new CreateOrderRequest(List.of(new CreateOrderRequest.Item(product.getId(), 1)),
                "DINE_IN", null, null, store.getId(), null, "CASH", null, null, table.getQrCode());
        long firstId = create(request, customerToken, "dine-key-1");
        long secondId = create(request, customerToken, "dine-key-2");
        assertEquals("OCCUPIED", tables.findById(table.getId()).orElseThrow().getServiceStatus());
        mvc.perform(put("/api/orders/{id}/status", firstId).header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"PREPARING\"}"))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/orders/{id}/status", firstId).header("Authorization", bearer(customerToken))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CONFIRMED\"}"))
                .andExpect(status().isForbidden());
        transition(firstId, adminToken, "CONFIRMED", null);
        transition(firstId, adminToken, "PREPARING", null);
        transition(firstId, adminToken, "READY", null);
        transition(firstId, adminToken, "COMPLETED", null);
        assertEquals("OCCUPIED", tables.findById(table.getId()).orElseThrow().getServiceStatus());
        transition(secondId, adminToken, "CONFIRMED", null);
        transition(secondId, adminToken, "PREPARING", null);
        transition(secondId, adminToken, "READY", null);
        transition(secondId, adminToken, "COMPLETED", null);
        assertEquals("AVAILABLE", tables.findById(table.getId()).orElseThrow().getServiceStatus());
        JsonNode detail = json.readTree(mvc.perform(get("/api/orders/admin/{id}", secondId).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertEquals(store.getName(), detail.get("storeName").asText());
        assertEquals(table.getTableNumber(), detail.get("tableNo").asText());
        assertEquals(table.getId(), detail.get("tableId").asLong());
        mvc.perform(get("/api/admin/tables/{id}/orders", table.getId()).header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());
        assertEquals(5, history.findByOrder_IdOrderByChangedAtAscIdAsc(secondId).size());
        mvc.perform(get("/api/orders/{id}/history", secondId).header("Authorization", bearer(customerToken)))
                .andExpect(status().isOk());
        mvc.perform(get("/api/orders/{id}/history", secondId).header("Authorization", bearer(jwt.generateToken(user("stage4-outsider")))))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/admin/tables/{id}", table.getId()).header("Authorization", bearer(adminToken)))
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/admin/stores/{id}", store.getId()).header("Authorization", bearer(adminToken)))
                .andExpect(status().isConflict());
    }

    @Test
    void deliveryAndPickupUseTheirOwnRoutesAndAdminCancellationRequiresReason() throws Exception {
        User customer = user("stage4-routes");
        User admin = user("stage4-cancel-admin"); admin.setRole(Role.ADMIN); admin = users.saveAndFlush(admin);
        String userToken = jwt.generateToken(customer), adminToken = jwt.generateToken(admin);
        Store store = store(); Product product = product();
        CreateOrderRequest pickup = new CreateOrderRequest(List.of(new CreateOrderRequest.Item(product.getId(), 1)),
                "PICKUP", null, null, store.getId(), null, "CASH", null);
        long pickupId = create(pickup, userToken, "pickup-stage4");
        transition(pickupId, adminToken, "CONFIRMED", null); transition(pickupId, adminToken, "PREPARING", null);
        transition(pickupId, adminToken, "READY", null); transition(pickupId, adminToken, "COMPLETED", null);

        Address address = addresses.saveAndFlush(Address.builder().user(customer).label("HOME").receiverName("Mai")
                .receiverPhone("0912345678").street("12 Lê Lợi").ward("Bến Nghé").district("Quận 1")
                .province("Hồ Chí Minh").isDefault(true).build());
        CreateOrderRequest delivery = new CreateOrderRequest(List.of(new CreateOrderRequest.Item(product.getId(), 1)),
                "DELIVERY", address.getId(), null, null, null, "COD", null);
        long deliveryId = create(delivery, userToken, "delivery-stage4");
        transition(deliveryId, adminToken, "CONFIRMED", null); transition(deliveryId, adminToken, "PREPARING", null);
        mvc.perform(put("/api/orders/{id}/status", deliveryId).header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"READY\"}"))
                .andExpect(status().isConflict());
        transition(deliveryId, adminToken, "DELIVERING", null); transition(deliveryId, adminToken, "COMPLETED", null);

        long cancelId = create(pickup, userToken, "cancel-stage4");
        mvc.perform(put("/api/orders/{id}/status", cancelId).header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CANCELLED\"}"))
                .andExpect(status().isBadRequest());
        transition(cancelId, adminToken, "CANCELLED", "Store closed unexpectedly");
        mvc.perform(put("/api/orders/{id}/status", cancelId).header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CONFIRMED\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void simultaneousStatusAndTableWritesAreSerialized() throws Exception {
        User customer = user("stage4-concurrent-customer");
        User admin = user("stage4-concurrent-admin"); admin.setRole(Role.ADMIN); admin = users.saveAndFlush(admin);
        String userToken = jwt.generateToken(customer), adminToken = jwt.generateToken(admin);
        Store store = store(); CafeTable table = table(store, "C1");
        CreateOrderRequest pickup = new CreateOrderRequest(List.of(new CreateOrderRequest.Item(product().getId(), 1)),
                "PICKUP", null, null, store.getId(), null, "CASH", null);
        long orderId = create(pickup, userToken, "concurrent-status-stage4");

        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            CountDownLatch start = new CountDownLatch(1);
            Future<Integer> confirm = pool.submit(() -> { start.await(); return statusWrite(orderId, adminToken, "CONFIRMED", null); });
            Future<Integer> confirmAgain = pool.submit(() -> { start.await(); return statusWrite(orderId, adminToken, "CONFIRMED", null); });
            Future<Integer> tableA = pool.submit(() -> { start.await(); return tableWrite(table.getId(), store.getId(), adminToken, "C1-A", true); });
            Future<Integer> tableB = pool.submit(() -> { start.await(); return tableWrite(table.getId(), store.getId(), adminToken, "C1-B", false); });
            start.countDown();
            int confirmStatus = confirm.get(10, TimeUnit.SECONDS), confirmAgainStatus = confirmAgain.get(10, TimeUnit.SECONDS);
            assertTrue((confirmStatus == 200 && confirmAgainStatus == 409) || (confirmStatus == 409 && confirmAgainStatus == 200));
            assertEquals(200, tableA.get(10, TimeUnit.SECONDS));
            assertEquals(200, tableB.get(10, TimeUnit.SECONDS));
            CafeTable saved = tables.findById(table.getId()).orElseThrow();
            assertEquals(Boolean.TRUE.equals(saved.getAvailable()) ? "AVAILABLE" : "INACTIVE", saved.getServiceStatus());
        } finally { pool.shutdownNow(); }
    }

    private long create(CreateOrderRequest request, String token, String key) throws Exception {
        JsonNode quote = json.readTree(mvc.perform(post("/api/orders/preview").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(request)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        JsonNode response = json.readTree(mvc.perform(post("/api/orders").header("Authorization", bearer(token))
                        .header("X-Confirmed-Shipping-Fee", quote.get("shippingFee").asText())
                        .header("X-Confirmed-Total-Amount", quote.get("totalAmount").asText())
                        .header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(request))).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
        return response.get("id").asLong();
    }
    private void transition(long id, String token, String state, String reason) throws Exception {
        String body = reason == null ? "{\"status\":\"" + state + "\"}" : "{\"status\":\"" + state + "\",\"reason\":\"" + reason + "\"}";
        mvc.perform(put("/api/orders/{id}/status", id).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());
    }
    private int statusWrite(long id, String token, String state, String reason) throws Exception {
        String body = reason == null ? "{\"status\":\"" + state + "\"}" : "{\"status\":\"" + state + "\",\"reason\":\"" + reason + "\"}";
        return mvc.perform(put("/api/orders/{id}/status", id).header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(body)).andReturn().getResponse().getStatus();
    }
    private int tableWrite(Long tableId, Long storeId, String token, String tableName, boolean available) throws Exception {
        return mvc.perform(put("/api/admin/tables/{id}", tableId).header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(new CafeTableRequest(storeId, "C1", tableName, 4, available))))
                .andReturn().getResponse().getStatus();
    }
    private Store store() { return stores.saveAndFlush(Store.builder().code("S-" + UUID.randomUUID().toString().substring(0, 8))
            .name("Cửa hàng thử").address("12 Lê Lợi").isOpen(true).available(true).build()); }
    private CafeTable table(Store store, String number) { return tables.saveAndFlush(CafeTable.builder().store(store)
            .tableNumber(number).tableName("Table " + number).capacity(4).available(true).serviceStatus("AVAILABLE").build()); }
    private Product product() { return products.saveAndFlush(Product.builder().name("Stage 4 Coffee").price(new BigDecimal("25000.00"))
            .category("SPECIAL_DRINKS").available(true).supportsSugar(true).supportsIce(true).supportsTemperature(true).build()); }
    private User user(String prefix) {
        String suffix = UUID.randomUUID().toString().replace("-", "");
        RegisterRequest r = new RegisterRequest(); r.setName("Stage 4 User"); r.setEmail(prefix + "-" + suffix + "@example.test");
        r.setPassword("IntegrationPassword123"); return auth.register(r);
    }
    private String bearer(String token) { return "Bearer " + token; }
    private static String testKey() { byte[] key = new byte[32]; new SecureRandom().nextBytes(key); return Base64.getEncoder().encodeToString(key); }
}
