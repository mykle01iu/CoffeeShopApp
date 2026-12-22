package com.coffeeshop.backend;

import com.coffeeshop.backend.service.MailjetEmailSender;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class MailjetEmailSenderTest {
    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) server.stop(0);
    }

    @Test
    void sendsOtpWithBasicAuthenticationAndSuccessResponse() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        final String[] authorization = new String[1];
        final String[] body = new String[1];
        server.createContext("/v3.1/send", exchange -> {
            authorization[0] = exchange.getRequestHeaders().getFirst("Authorization");
            body[0] = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            byte[] response = "{\"Messages\":[{\"Status\":\"success\"}]}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();

        sender(url()).sendPasswordResetOtp("customer@example.test", "123456");

        assertEquals("Basic " + Base64.getEncoder().encodeToString("test-key:test-secret".getBytes(StandardCharsets.UTF_8)),
                authorization[0]);
        JsonNode payload = JsonMapper.builder().build().readTree(body[0]);
        assertEquals("123456", extractOtp(payload));
        assertEquals("customer@example.test", payload.path("Messages").get(0).path("To").get(0).path("Email").asText());
    }

    @Test
    void handlesHttpAuthenticationRateLimitAndServerErrors() throws Exception {
        for (int status : new int[]{401, 403, 429, 500, 503}) {
            HttpServer current = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            current.createContext("/v3.1/send", exchange -> {
                exchange.sendResponseHeaders(status, -1);
                exchange.close();
            });
            current.start();
            try {
                assertThrows(ResponseStatusException.class,
                        () -> sender("http://127.0.0.1:" + current.getAddress().getPort() + "/v3.1/send")
                                .sendPasswordResetOtp("customer@example.test", "123456"));
            } finally {
                current.stop(0);
            }
        }
    }

    @Test
    void rejectsHttp200WithMessageLevelFailureOrMalformedResponse() throws Exception {
        for (String responseBody : new String[]{
                "{\"Messages\":[{\"Status\":\"error\"}]}",
                "{\"Messages\":[]}",
                "not-json"}) {
            HttpServer current = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            current.createContext("/v3.1/send", exchange -> {
                byte[] response = responseBody.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, response.length);
                exchange.getResponseBody().write(response);
                exchange.close();
            });
            current.start();
            try {
                assertThrows(ResponseStatusException.class,
                        () -> sender("http://127.0.0.1:" + current.getAddress().getPort() + "/v3.1/send")
                                .sendPasswordResetOtp("customer@example.test", "123456"));
            } finally {
                current.stop(0);
            }
        }
    }

    @Test
    void handlesTimeoutAndConnectionFailure() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v3.1/send", exchange -> {
            try {
                Thread.sleep(1500);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.start();
        MailjetEmailSender timeoutSender = new MailjetEmailSender(HttpClient.newHttpClient(),
                JsonMapper.builder().build(), "test-key", "test-secret",
                "sender@example.test", "Mộc Miên Coffee", url(), Duration.ofMillis(100), 5);
        assertThrows(ResponseStatusException.class,
                () -> timeoutSender.sendPasswordResetOtp("customer@example.test", "123456"));

        MailjetEmailSender connectionSender = new MailjetEmailSender(HttpClient.newHttpClient(),
                JsonMapper.builder().build(), "test-key", "test-secret",
                "sender@example.test", "Mộc Miên Coffee",
                "http://127.0.0.1:1/v3.1/send", Duration.ofSeconds(1), 5);
        assertThrows(ResponseStatusException.class,
                () -> connectionSender.sendPasswordResetOtp("customer@example.test", "123456"));
    }

    @Test
    void rejectsMissingConfiguration() {
        assertThrows(IllegalArgumentException.class,
                () -> new MailjetEmailSender(HttpClient.newHttpClient(), JsonMapper.builder().build(),
                        "", "secret", "sender@example.test", "Mộc Miên Coffee",
                        "https://api.mailjet.com/v3.1/send", Duration.ofSeconds(10), 5));
    }

    private String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/v3.1/send";
    }

    private MailjetEmailSender sender(String url) {
        return new MailjetEmailSender(HttpClient.newHttpClient(), JsonMapper.builder().build(),
                "test-key", "test-secret", "sender@example.test", "Mộc Miên Coffee",
                url, Duration.ofSeconds(2), 5);
    }

    private String extractOtp(JsonNode payload) {
        return payload.path("Messages").get(0).path("HTMLPart").asText()
                .replaceAll("(?s).*<div style=\"font-size:38px;font-weight:bold;letter-spacing:10px;color:#28543b\">(\\d{6})</div>.*", "$1");
    }

}
