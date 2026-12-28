package com.coffeeshop.backend;

import com.coffeeshop.backend.dto.CreateOrderRequest;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OrderCheckoutIntegrationTest {
    private static final String TEST_JWT_KEY = createTestJwtKey();

    @Autowired MockMvc mockMvc;
    private final JsonMapper objectMapper = JsonMapper.builder().build();
    @Autowired AuthService authService;
    @Autowired JwtService jwtService;
    @Autowired ProductRepository productRepository;
    @Autowired ProductSizeRepository productSizeRepository;
    @Autowired ToppingRepository toppingRepository;
    @Autowired ProductToppingRepository productToppingRepository;
    @Autowired AddressRepository addressRepository;
    @Autowired OrderRepository orderRepository;
    @Autowired StoreRepository storeRepository;
    @Autowired UserRepository userRepository;
    @Autowired OrderStatusHistoryRepository historyRepository;

    @DynamicPropertySource
    static void jwtProperties(DynamicPropertyRegistry registry) {
        registry.add("jwt.secret", () -> TEST_JWT_KEY);
    }

    @Test
    void previewAndCreateUseServerPricesAllowDuplicateProductLinesAndReplayKey() throws Exception {
        User user = user("checkout");
        user.setPhone("0912345678");
        user = userRepository.saveAndFlush(user);
        Product product = product("30000.00");
        ProductSize medium = size(product, "M", "0.00");
        ProductSize large = size(product, "L", "10000.00");
        Topping topping = topping(product, "5000.00");
        Address address = address(user);
        String token = jwtService.generateToken(user);

        CreateOrderRequest request = new CreateOrderRequest(List.of(
                new CreateOrderRequest.Item(product.getId(), 1, "M", List.of(topping.getId()), 50,
                        "LESS", "COLD", false, "No straw"),
                new CreateOrderRequest.Item(product.getId(), 1, "L", List.of(), 100,
                        "NONE", "HOT", true, null)),
                "DELIVERY", address.getId(), "Ring bell", null, null, "VIETQR", "Please deliver carefully");
        String json = objectMapper.writeValueAsString(request);
        long beforePreview = orderRepository.count();

        JsonNode preview = objectMapper.readTree(mockMvc.perform(post("/api/orders/preview")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertMoney("75000.00", preview.get("subtotal").decimalValue());
        assertMoney("15000.00", preview.get("shippingFee").decimalValue());
        assertMoney("90000.00", preview.get("totalAmount").decimalValue());
        assertEquals(beforePreview, orderRepository.count());

        JsonNode created = objectMapper.readTree(mockMvc.perform(post("/api/orders")
                        .header("X-Confirmed-Shipping-Fee", preview.get("shippingFee").asText())
                        .header("X-Confirmed-Total-Amount", preview.get("totalAmount").asText())
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "checkout-key-1")
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        assertMoney("90000.00", created.get("totalAmount").decimalValue());
        assertEquals(user.getPhone(), created.get("customerPhone").asText());
        assertEquals("0900000000", created.get("shipPhone").asText());
        assertEquals("VIETQR", created.get("paymentMethod").asText());
        assertEquals("PENDING", created.get("paymentStatus").asText());
        assertEquals(2, created.get("items").size());
        assertEquals("M", created.get("items").get(0).get("size").asText());
        assertEquals("L", created.get("items").get(1).get("size").asText());
        assertEquals(topping.getName(), created.get("items").get(0).get("toppings").get(0).get("name").asText());
        assertNotNull(created.get("orderCode").asText());

        long id = created.get("id").asLong();
        JsonNode replay = objectMapper.readTree(mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "checkout-key-1")
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        assertEquals(id, replay.get("id").asLong());
        assertEquals(1, orderRepository.findAll().stream().filter(order -> order.getId().equals(id)).count());

        product.setPrice(new BigDecimal("40000.00"));
        productRepository.saveAndFlush(product);
        JsonNode oldDetail = objectMapper.readTree(mockMvc.perform(get("/api/orders/my/{id}", id)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertMoney("90000.00", oldDetail.get("totalAmount").decimalValue());

        mockMvc.perform(post("/api/orders/my/{id}/reorder", id)
                        .header("X-Confirmed-Shipping-Fee", "15000")
                        .header("X-Confirmed-Total-Amount", "110000")
                        .header("Authorization", "Bearer " + token)
                        .header("Idempotency-Key", "checkout-reorder-1"))
                .andExpect(status().isCreated());
    }

    @Test
    void rejectsClientPricesForeignAddressesAndInvalidToppingsAndKeepsPickupFree() throws Exception {
        User user = user("invalid-checkout");
        User other = user("other-checkout");
        Product product = product("30000.00");
        size(product, "M", "0.00");
        Topping topping = topping(product, "5000.00");
        Address foreignAddress = address(other);
        String token = jwtService.generateToken(user);

        String foreign = objectMapper.writeValueAsString(new CreateOrderRequest(
                List.of(new CreateOrderRequest.Item(product.getId(), 1, "M", List.of(), null, null, null, null, null)),
                "DELIVERY", foreignAddress.getId(), null, null, null, "CASH", null));
        mockMvc.perform(post("/api/orders/preview").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(foreign))
                .andExpect(status().isNotFound());

        String invalidTopping = """
                {"items":[{"productId":%d,"quantity":1,"size":"M","toppingIds":[999999],"unitPrice":0.01}],"fulfillment":"PICKUP"}
                """.formatted(product.getId());
        mockMvc.perform(post("/api/orders/preview").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(invalidTopping))
                .andExpect(status().isBadRequest());

        Store pickupStore = storeRepository.saveAndFlush(Store.builder().code("CHECKOUT-" + UUID.randomUUID().toString().substring(0, 8))
                .name("Checkout Store").address("12 Le Loi").isOpen(true).available(true).build());
        CreateOrderRequest pickup = new CreateOrderRequest(List.of(new CreateOrderRequest.Item(product.getId(), 1,
                "M", List.of(topping.getId()), null, null, null, null, null)),
                "PICKUP", null, null, pickupStore.getId(), null, "CASH", null);
        JsonNode quote = objectMapper.readTree(mockMvc.perform(post("/api/orders/preview")
                        .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(pickup)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertMoney("0.00", quote.get("shippingFee").decimalValue());
        assertMoney("35000.00", quote.get("totalAmount").decimalValue());
    }

    @Test
    void userCannotReadAnotherOrderAndCanCancelPendingAndReviewCompletedOnlyOnce() throws Exception {
        User owner = user("owner-order");
        User other = user("other-order");
        Product product = product("10000.00");
        String ownerToken = jwtService.generateToken(owner);
        String otherToken = jwtService.generateToken(other);
        String body = objectMapper.writeValueAsString(new CreateOrderRequest(
                List.of(new CreateOrderRequest.Item(product.getId(), 1))));

        JsonNode pending = objectMapper.readTree(mockMvc.perform(post("/api/orders")
                        .header("X-Confirmed-Shipping-Fee", "0")
                        .header("X-Confirmed-Total-Amount", "10000")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        long pendingId = pending.get("id").asLong();
        mockMvc.perform(get("/api/orders/my/{id}", pendingId).header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/orders/my/{id}/cancel", pendingId)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Changed my mind\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/orders/my/{id}/cancel", pendingId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isConflict());

        JsonNode second = objectMapper.readTree(mockMvc.perform(post("/api/orders")
                        .header("X-Confirmed-Shipping-Fee", "0")
                        .header("X-Confirmed-Total-Amount", "10000")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
        Order complete = orderRepository.findById(second.get("id").asLong()).orElseThrow();
        complete.setStatus("COMPLETED");
        orderRepository.saveAndFlush(complete);
        mockMvc.perform(post("/api/orders/my/{id}/review", complete.getId())
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"rating\":5,\"comment\":\"Rất ngon\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/orders/my/{id}/review", complete.getId())
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"rating\":4}"))
                .andExpect(status().isConflict());
    }

    private User user(String prefix) {
        String suffix = UUID.randomUUID().toString().replace("-", "");
        com.coffeeshop.backend.dto.RegisterRequest request = new com.coffeeshop.backend.dto.RegisterRequest();
        request.setName("Order Customer");
        request.setEmail(prefix + "-" + suffix + "@example.test");
        request.setPhone(null);
        request.setPassword("IntegrationPassword123");
        return authService.register(request);
    }

    private Product product(String price) {
        return productRepository.saveAndFlush(Product.builder().name("Checkout Coffee")
                .description("Vietnamese product").price(new BigDecimal(price)).category("SPECIAL_DRINKS")
                .available(true).supportsSugar(true).supportsIce(true).supportsTemperature(true).build());
    }

    private ProductSize size(Product product, String name, String addition) {
        return productSizeRepository.saveAndFlush(ProductSize.builder().product(product).size(name)
                .priceAddition(new BigDecimal(addition)).build());
    }

    private Topping topping(Product product, String price) {
        Topping topping = toppingRepository.saveAndFlush(Topping.builder().name("Topping-" + UUID.randomUUID())
                .price(new BigDecimal(price)).available(true).build());
        productToppingRepository.saveAndFlush(ProductTopping.builder().product(product).topping(topping).build());
        return topping;
    }

    private Address address(User user) {
        return addressRepository.saveAndFlush(Address.builder().user(user).label("HOME")
                .receiverName("Nguyễn Thị Mai").receiverPhone("0900000000").street("12 Đường Lê Lợi")
                .ward("Phường Bến Nghé").district("Quận 1").province("Thành phố Hồ Chí Minh")
                .isDefault(true).build());
    }

    private static String createTestJwtKey() {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }

    private static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual));
    }
}
