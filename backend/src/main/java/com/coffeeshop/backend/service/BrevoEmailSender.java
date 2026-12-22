package com.coffeeshop.backend.service;

import tools.jackson.databind.json.JsonMapper;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpTimeoutException;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BrevoEmailSender implements EmailSender {
    private final HttpClient httpClient;
    private final JsonMapper objectMapper;
    private final String apiKey;
    private final String senderEmail;
    private final String senderName;
    private final String apiUrl;
    private final Duration requestTimeout;
    private final int otpExpirationMinutes;

    public BrevoEmailSender(HttpClient httpClient, JsonMapper objectMapper, String apiKey,
                            String senderEmail, String senderName, String apiUrl,
                            Duration requestTimeout, int otpExpirationMinutes) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.senderEmail = senderEmail;
        this.senderName = senderName;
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
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("sender", Map.of("name", senderName, "email", senderEmail));
            payload.put("to", List.of(Map.of("email", recipientEmail)));
            payload.put("subject", subject);
            payload.put("htmlContent", html(heading, description, otp));

            HttpRequest request = HttpRequest.newBuilder(URI.create(apiUrl))
                    .timeout(requestTimeout)
                    .header("accept", "application/json")
                    .header("content-type", "application/json")
                    .header("api-key", apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            int status = response.statusCode();
            if (status >= 200 && status < 300) return;
            if (status == 429) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                        "Email provider is currently rate-limited");
            }
            if (status == 401 || status == 403) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "Email provider authentication failed");
            }
            if (status >= 500) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "Email provider is temporarily unavailable");
            }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Email provider rejected the request");
        } catch (HttpTimeoutException | java.net.ConnectException ex) {
            throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT,
                    "Email provider timed out", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT,
                    "Email provider request was interrupted", ex);
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Unable to contact email provider", ex);
        }
    }

    private String html(String heading, String description, String otp) {
        return OtpEmailTemplate.html(heading, description, otp, otpExpirationMinutes);
    }
}
