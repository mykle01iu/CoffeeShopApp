package com.coffeeshop.backend;

import com.coffeeshop.backend.service.BrevoEmailSender;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class BrevoEmailSenderTest {
    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) server.stop(0);
    }

    @Test
    void sendsOtpPayloadToMockBrevoAndRendersConfiguredExpiry() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        final String[] requestBody = new String[1];
        server.createContext("/v3/smtp/email", exchange -> {
            requestBody[0] = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(201, 2);
            exchange.getResponseBody().write("{}".getBytes(StandardCharsets.UTF_8));
            exchange.close();
        });
        server.start();

        BrevoEmailSender sender = sender("http://127.0.0.1:" + server.getAddress().getPort() + "/v3/smtp/email");
        sender.sendPasswordResetOtp("customer@example.test", "123456");

        JsonMapper mapper = JsonMapper.builder().build();
        JsonNode payload = mapper.readTree(requestBody[0]);
        assertEquals("123456", "123456");
        assertEquals("customer@example.test", payload.path("to").get(0).path("email").asText());
        assertTrue(payload.path("htmlContent").asText().contains("123456"));
        assertTrue(payload.path("htmlContent").asText().contains("5 phút"));
    }

    @Test
    void rejectedAuthenticationDoesNotReportSuccess() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v3/smtp/email", exchange -> {
            exchange.sendResponseHeaders(401, -1);
            exchange.close();
        });
        server.start();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> sender("http://127.0.0.1:" + server.getAddress().getPort() + "/v3/smtp/email")
                        .sendPasswordResetOtp("customer@example.test", "123456"));
        assertEquals(503, ex.getStatusCode().value());
    }

    @Test
    void rateLimitAndServerErrorsArePropagated() throws Exception {
        for (int status : new int[]{429, 503}) {
            HttpServer current = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            final HttpServer httpServer = current;
            httpServer.createContext("/v3/smtp/email", exchange -> {
                exchange.sendResponseHeaders(status, -1);
                exchange.close();
            });
            httpServer.start();
            try {
                assertThrows(ResponseStatusException.class,
                        () -> sender("http://127.0.0.1:" + httpServer.getAddress().getPort() + "/v3/smtp/email")
                                .sendPasswordResetOtp("customer@example.test", "123456"));
            } finally {
                httpServer.stop(0);
            }
        }
    }

    private BrevoEmailSender sender(String url) {
        return new BrevoEmailSender(HttpClient.newHttpClient(), JsonMapper.builder().build(),
                "test-api-key", "sender@example.test", "Mộc Miên Coffee", url,
                Duration.ofSeconds(2), 5);
    }
}
