package com.coffeeshop.backend.service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpTimeoutException;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MailjetEmailSender implements EmailSender {
    private final HttpClient httpClient;
    private final JsonMapper jsonMapper;
    private final String apiKey;
    private final String secretKey;
    private final String senderEmail;
    private final String senderName;
    private final String apiUrl;
    private final Duration requestTimeout;
    private final int otpExpirationMinutes;

    public MailjetEmailSender(HttpClient httpClient, JsonMapper jsonMapper, String apiKey,
                              String secretKey, String senderEmail, String senderName,
                              String apiUrl, Duration requestTimeout, int otpExpirationMinutes) {
        if (blank(apiKey) || blank(secretKey) || blank(senderEmail)) {
            throw new IllegalArgumentException("Mailjet API key, secret key and sender email are required");
        }
        this.httpClient = httpClient;
        this.jsonMapper = jsonMapper;
        this.apiKey = apiKey;
        this.secretKey = secretKey;
        this.senderEmail = senderEmail;
        this.senderName = blank(senderName) ? "Mộc Miên Coffee" : senderName;
        this.apiUrl = apiUrl;
        this.requestTimeout = requestTimeout;
        this.otpExpirationMinutes = otpExpirationMinutes;
    }

    @Override
    public void sendPasswordResetOtp(String email, String otp) {
        send(email, "Mộc Miên Coffee - Mã OTP đặt lại mật khẩu",
                "Đặt lại mật khẩu", otp,
                "Bạn vừa yêu cầu đặt lại mật khẩu cho tài khoản Mộc Miên Coffee.");
    }

    @Override
    public void sendEmailChangeOtp(String email, String otp) {
        send(email, "Mộc Miên Coffee - Mã OTP xác nhận email",
                "Xác nhận thay đổi email", otp,
                "Bạn vừa yêu cầu thay đổi địa chỉ email cho tài khoản Mộc Miên Coffee.");
    }

    private void send(String recipientEmail, String subject, String heading, String otp, String description) {
        try {
            Map<String, Object> message = new LinkedHashMap<>();
            message.put("From", Map.of("Email", senderEmail, "Name", senderName));
            message.put("To", List.of(Map.of("Email", recipientEmail)));
            message.put("Subject", subject);
            message.put("HTMLPart", OtpEmailTemplate.html(heading, description, otp, otpExpirationMinutes));
            Map<String, Object> payload = Map.of("Messages", List.of(message));
            String credentials = apiKey + ":" + secretKey;
            String authorization = "Basic " + Base64.getEncoder()
                    .encodeToString(credentials.getBytes(StandardCharsets.UTF_8));

            HttpRequest request = HttpRequest.newBuilder(URI.create(apiUrl))
                    .timeout(requestTimeout)
                    .header("Accept", "application/json")
                    .header("Content-Type", "application/json")
                    .header("Authorization", authorization)
                    .POST(HttpRequest.BodyPublishers.ofString(jsonMapper.writeValueAsString(payload)))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            int status = response.statusCode();
            if (status == 401 || status == 403) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "Email provider authentication failed");
            }
            if (status == 429) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                        "Email provider is currently rate-limited");
            }
            if (status >= 500) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "Email provider is temporarily unavailable");
            }
            if (status < 200 || status >= 300) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "Email provider rejected the request");
            }
            validateSuccessResponse(response.body());
        } catch (HttpTimeoutException ex) {
            throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT,
                    "Email provider timed out", ex);
        } catch (ConnectException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Unable to connect to email provider", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT,
                    "Email provider request was interrupted", ex);
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Unable to process email provider response", ex);
        }
    }

    private void validateSuccessResponse(String body) {
        try {
            JsonNode root = jsonMapper.readTree(body);
            JsonNode messages = root.path("Messages");
            if (!messages.isArray() || messages.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "Email provider response did not contain messages");
            }
            for (JsonNode message : messages) {
                if (!"success".equalsIgnoreCase(message.path("Status").asText())) {
                    throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                            "Email provider reported a message-level failure");
                }
            }
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Email provider response was malformed", ex);
        }
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
