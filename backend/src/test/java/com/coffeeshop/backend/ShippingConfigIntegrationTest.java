package com.coffeeshop.backend;

import com.coffeeshop.backend.dto.CreateOrderRequest;
import com.coffeeshop.backend.entity.*;
import com.coffeeshop.backend.repository.*;
import com.coffeeshop.backend.security.JwtService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Real HTTP/security/service/repositories with committed transactions in a separate H2 database.
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:shipping_config_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "mocmien.order.shipping-fee=777",
        "mocmien.order.free-shipping-threshold=1"
})
@AutoConfigureMockMvc
class ShippingConfigIntegrationTest {
    private static final String JWT_KEY = testKey();
    private final JsonMapper json = JsonMapper.builder().build();
    @Autowired MockMvc mvc;
    @Autowired JwtService jwt;
    @Autowired AppConfigRepository configs;
    @Autowired UserRepository users;
    @Autowired ProductRepository products;
    @Autowired AddressRepository addresses;
    @Autowired StoreRepository stores;
    @Autowired CafeTableRepository tables;
    @Autowired OrderRepository orders;
    @Autowired OrderStatusHistoryRepository history;
    @Autowired JdbcTemplate jdbc;
    private User customer;
    private String token;
    private String adminToken;
    private Product product;
    private Address address;
    private Store store;
    private CafeTable table;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("jwt.secret", () -> JWT_KEY);
    }

    @BeforeEach
    void setup() {
        configs.deleteAll();
        customer = user(Role.USER);
        token = jwt.generateToken(customer);
        adminToken = jwt.generateToken(user(Role.ADMIN));
        product = products.saveAndFlush(Product.builder().name("Shipping test coffee")
                .price(new BigDecimal("30000.00")).category("SPECIAL_DRINKS").available(true).build());
        address = addresses.saveAndFlush(Address.builder().user(customer).label("HOME")
                .receiverName("Customer").receiverPhone("0912345678").street("12 Le Loi")
                .ward("Ben Nghe").district("Quan 1").province("Ho Chi Minh").isDefault(true).build());
        store = stores.saveAndFlush(Store.builder().code("SHIP-" + UUID.randomUUID().toString().substring(0, 8))
                .name("Shipping store").address("12 Le Loi").isOpen(true).available(true).build());
        table = tables.saveAndFlush(CafeTable.builder().store(store).tableNumber("A1")
                .capacity(4).available(true).serviceStatus("AVAILABLE").build());
    }

    @ParameterizedTest
    @CsvSource({"DELIVERY,98000,15000", "DELIVERY,99000,0", "DELIVERY,100000,0",
            "PICKUP,30000,0", "DINE_IN,30000,0"})
    void missingConfigUsesDefaultsAndPreviewMatchesCreate(String fulfillment, String subtotal, String fee) throws Exception {
        price(subtotal);
        mvc.perform(get("/api/admin/app-config").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.shippingFee").value(15000))
                .andExpect(jsonPath("$.freeShippingThreshold").value(99000));
        CreateOrderRequest request = request(fulfillment);
        JsonNode quote = preview(request);
        money(subtotal, quote.get("subtotal"));
        money(fee, quote.get("shippingFee"));
        JsonNode created = body(create(request, UUID.randomUUID().toString(), quote).andExpect(status().isCreated()));
        money(quote.get("totalAmount").asText(), created.get("totalAmount"));
        money(fee, created.get("shippingFee"));
        assertEquals(0, configs.count(), "GET, preview and create must not insert fallback config");
    }

    @ParameterizedTest
    @CsvSource({"0,99000,0", "18000,0,0", "0,0,0", "18000,99000,18000"})
    void zeroValuesAreValidAndPersisted(String fee, String threshold, String charged) throws Exception {
        saveConfig(fee, threshold);
        mvc.perform(get("/api/admin/app-config").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.shippingFee").value(Integer.parseInt(fee)))
                .andExpect(jsonPath("$.freeShippingThreshold").value(Integer.parseInt(threshold)));
        mvc.perform(get("/api/app-config")).andExpect(status().isOk())
                .andExpect(jsonPath("$.shippingFee").value(Integer.parseInt(fee)));
        JsonNode quote = preview(request("DELIVERY"));
        money(charged, quote.get("shippingFee"));
        JsonNode made = body(create(request("DELIVERY"), UUID.randomUUID().toString(), quote).andExpect(status().isCreated()));
        money(charged, made.get("shippingFee"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"shippingFee", "freeShippingThreshold"})
    void rejectsNegativeConfigWithoutChangingSavedValues(String field) throws Exception {
        saveConfig("17000", "80000");
        mvc.perform(put("/api/admin/app-config").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"" + field + "\":-0.01}"))
                .andExpect(status().isBadRequest());
        AppConfig stored = configs.findById(1).orElseThrow();
        assertEquals(0, new BigDecimal("17000").compareTo(stored.getShippingFee()));
        assertEquals(0, new BigDecimal("80000").compareTo(stored.getFreeShippingThreshold()));
    }

    @Test
    void nullFieldsUseDefaultsWithoutWritingDuringReads() throws Exception {
        saveConfig("0", "0");
        jdbc.update("update app_config set shipping_fee = null, free_shipping_threshold = null where id = 1");
        mvc.perform(get("/api/admin/app-config").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.shippingFee").value(15000))
                .andExpect(jsonPath("$.freeShippingThreshold").value(99000));
        money("15000", preview(request("DELIVERY")).get("shippingFee"));
        assertNull(configs.findById(1).orElseThrow().getShippingFee());
        assertNull(configs.findById(1).orElseThrow().getFreeShippingThreshold());
        mvc.perform(put("/api/admin/app-config").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"shippingFee\":null,\"freeShippingThreshold\":null}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.shippingFee").value(15000))
                .andExpect(jsonPath("$.freeShippingThreshold").value(99000));
    }

    @Test
    void invalidStoredConfigFailsExplicitlyInsteadOfBecomingFreeShipping() throws Exception {
        saveConfig("15000", "99000");
        jdbc.update("update app_config set shipping_fee = -1 where id = 1");
        mvc.perform(get("/api/admin/app-config").header("Authorization", bearer(adminToken)))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/orders/preview").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(request("DELIVERY"))))
                .andExpect(status().isConflict());
        assertEquals(0, new BigDecimal("-1").compareTo(configs.findById(1).orElseThrow().getShippingFee()));
    }

    @Test
    void updateIsImmediateAndOldOrderAndIdempotentReplayKeepTheirSnapshots() throws Exception {
        CreateOrderRequest request = request("DELIVERY");
        JsonNode oldQuote = preview(request);
        String key = UUID.randomUUID().toString();
        JsonNode old = body(create(request, key, oldQuote).andExpect(status().isCreated()));
        saveConfig("23000", "120000");
        JsonNode fresh = preview(request);
        money("23000", fresh.get("shippingFee"));
        money("53000", fresh.get("totalAmount"));
        JsonNode made = body(create(request, UUID.randomUUID().toString(), fresh).andExpect(status().isCreated()));
        money("23000", made.get("shippingFee"));
        JsonNode unchanged = body(mvc.perform(get("/api/orders/my/{id}", old.get("id").asLong())
                .header("Authorization", bearer(token))).andExpect(status().isOk()));
        money("15000", unchanged.get("shippingFee"));
        money("45000", unchanged.get("totalAmount"));
        long count = orders.count();
        JsonNode replay = body(create(request, key, null).andExpect(status().isCreated()));
        assertEquals(old.get("id"), replay.get("id"));
        money("15000", replay.get("shippingFee"));
        assertEquals(count, orders.count());
        price("30001");
        CreateOrderRequest changedPayload = new CreateOrderRequest(List.of(new CreateOrderRequest.Item(product.getId(), 2)),
                "DELIVERY", address.getId(), null, null, null, "CASH", null);
        create(changedPayload, key, fresh).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Idempotency key was already used with a different request"));
    }

    @ParameterizedTest
    @CsvSource({"20000,99000,20000", "15000,30000,0"})
    void configChangeRequiresConfirmationAndSameKeyCanRetry(String fee, String threshold, String charged) throws Exception {
        CreateOrderRequest request = request("DELIVERY");
        JsonNode oldQuote = preview(request);
        saveConfig(fee, threshold);
        long before = orders.count();
        long beforeHistory = history.count();
        String key = UUID.randomUUID().toString();
        JsonNode conflict = body(create(request, key, oldQuote).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("QUOTE_CHANGED")));
        money(charged, conflict.get("quote").get("shippingFee"));
        assertEquals(before, orders.count());
        assertEquals(beforeHistory, history.count());
        JsonNode made = body(create(request, key, conflict.get("quote")).andExpect(status().isCreated()));
        money(charged, made.get("shippingFee"));
        assertEquals(before + 1, orders.count());
    }

    @Test
    void changedTotalWithSameFeeAndChangedFeeWithSameTotalAreBothDetected() throws Exception {
        CreateOrderRequest request = request("DELIVERY");
        JsonNode old = preview(request);
        price("31000");
        create(request, UUID.randomUUID().toString(), old).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("QUOTE_CHANGED"))
                .andExpect(jsonPath("$.quote.shippingFee").value(15000))
                .andExpect(jsonPath("$.quote.totalAmount").value(46000));
        saveConfig("14000", "99000");
        create(request, UUID.randomUUID().toString(), old).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("QUOTE_CHANGED"))
                .andExpect(jsonPath("$.quote.shippingFee").value(14000))
                .andExpect(jsonPath("$.quote.totalAmount").value(45000));
    }

    @Test
    void furtherChangeAfterConflictRequiresConfirmationAgain() throws Exception {
        CreateOrderRequest request = request("DELIVERY");
        JsonNode old = preview(request);
        saveConfig("20000", "99000");
        String key = UUID.randomUUID().toString();
        JsonNode conflict = body(create(request, key, old).andExpect(status().isConflict()));
        saveConfig("25000", "99000");
        create(request, key, conflict.get("quote")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("QUOTE_CHANGED"))
                .andExpect(jsonPath("$.quote.shippingFee").value(25000));
    }

    @ParameterizedTest
    @ValueSource(strings = {"DELIVERY", "PICKUP", "DINE_IN"})
    void missingConfirmationCannotCreateOrOccupyTable(String fulfillment) throws Exception {
        long before = orders.count();
        CreateOrderRequest request = request(fulfillment);
        String key = UUID.randomUUID().toString();
        JsonNode conflict = body(create(request, key, null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("QUOTE_CONFIRMATION_REQUIRED")));
        assertEquals(before, orders.count());
        assertEquals("AVAILABLE", tables.findById(table.getId()).orElseThrow().getServiceStatus());
        create(request, key, conflict.get("quote")).andExpect(status().isCreated());
    }

    @Test
    void partialNegativeAndMalformedConfirmationAreRejectedAndLegacyNeedsConfirmation() throws Exception {
        CreateOrderRequest legacy = new CreateOrderRequest(List.of(new CreateOrderRequest.Item(product.getId(), 1)));
        mvc.perform(post("/api/orders").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(legacy)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("QUOTE_CONFIRMATION_REQUIRED"));
        for (String total : List.of("-1", "not-a-number")) {
            mvc.perform(post("/api/orders").header("Authorization", bearer(token))
                            .header("X-Confirmed-Shipping-Fee", "0").header("X-Confirmed-Total-Amount", total)
                            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(legacy)))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(post("/api/orders").header("Authorization", bearer(token))
                        .header("X-Confirmed-Shipping-Fee", "0")
                        .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(legacy)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("QUOTE_CONFIRMATION_REQUIRED"));
    }

    @Test
    void reorderRequiresCurrentPriceConfirmation() throws Exception {
        CreateOrderRequest request = request("DELIVERY");
        JsonNode oldQuote = preview(request);
        JsonNode old = body(create(request, UUID.randomUUID().toString(), oldQuote).andExpect(status().isCreated()));
        saveConfig("21000", "99000");
        String key = UUID.randomUUID().toString();
        String route = "/api/orders/my/" + old.get("id").asLong() + "/reorder";
        JsonNode conflict = body(mvc.perform(post(route).header("Authorization", bearer(token))
                .header("Idempotency-Key", key)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("QUOTE_CONFIRMATION_REQUIRED")));
        money("21000", conflict.get("quote").get("shippingFee"));
        mvc.perform(post(route).header("Authorization", bearer(token)).header("Idempotency-Key", key)
                        .header("X-Confirmed-Shipping-Fee", "15000").header("X-Confirmed-Total-Amount", "45000"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("QUOTE_CHANGED"));
        JsonNode made = body(mvc.perform(post(route).header("Authorization", bearer(token)).header("Idempotency-Key", key)
                        .header("X-Confirmed-Shipping-Fee", "21000").header("X-Confirmed-Total-Amount", "51000"))
                .andExpect(status().isCreated()));
        assertNotEquals(old.get("id"), made.get("id"));
        money("21000", made.get("shippingFee"));
    }

    @Test
    void adminConfigIsProtectedAndPublicReadRemainsAvailable() throws Exception {
        mvc.perform(get("/api/admin/app-config")).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/admin/app-config").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/app-config").header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/admin/app-config").header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"shippingFee\":0}"))
                .andExpect(status().isForbidden());
        assertEquals(0, configs.count());
        saveConfig("18000", "100000");
        mvc.perform(get("/api/admin/app-config").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.shippingFee").value(18000));
        mvc.perform(get("/api/app-config")).andExpect(status().isOk()).andExpect(jsonPath("$.shippingFee").value(18000));
    }

    private void saveConfig(String fee, String threshold) throws Exception {
        mvc.perform(put("/api/admin/app-config").header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"shippingFee\":" + fee
                                + ",\"freeShippingThreshold\":" + threshold + "}"))
                .andExpect(status().isOk());
    }

    private CreateOrderRequest request(String fulfillment) {
        return new CreateOrderRequest(List.of(new CreateOrderRequest.Item(product.getId(), 1)), fulfillment,
                "DELIVERY".equals(fulfillment) ? address.getId() : null, null,
                "DELIVERY".equals(fulfillment) ? null : store.getId(), null, "CASH", null,
                "DINE_IN".equals(fulfillment) ? table.getId() : null, null);
    }

    private JsonNode preview(CreateOrderRequest request) throws Exception {
        return body(mvc.perform(post("/api/orders/preview").header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(request))).andExpect(status().isOk()));
    }

    private ResultActions create(CreateOrderRequest request, String key, JsonNode quote) throws Exception {
        MockHttpServletRequestBuilder builder = post("/api/orders").header("Authorization", bearer(token))
                .header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(request));
        if (quote != null) {
            builder.header("X-Confirmed-Shipping-Fee", quote.get("shippingFee").asText())
                    .header("X-Confirmed-Total-Amount", quote.get("totalAmount").asText());
        }
        return mvc.perform(builder);
    }

    private JsonNode body(ResultActions response) throws Exception {
        return json.readTree(response.andReturn().getResponse().getContentAsString());
    }

    private void price(String value) {
        product.setPrice(new BigDecimal(value));
        product = products.saveAndFlush(product);
    }

    private User user(Role role) {
        return users.saveAndFlush(User.builder().name("Shipping customer").email(UUID.randomUUID() + "@example.test")
                .password("test-hash").role(role).build());
    }

    private static String testKey() {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }

    private String bearer(String value) { return "Bearer " + value; }

    private void money(String expected, JsonNode actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual.decimalValue()));
    }
}
