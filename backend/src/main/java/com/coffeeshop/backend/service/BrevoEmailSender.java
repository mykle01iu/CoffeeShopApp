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
        return """
                <!doctype html>
                <html><body style="margin:0;background:#f5f1e8;font-family:Arial,sans-serif;color:#26352b">
                  <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="background:#f5f1e8;padding:32px 12px">
                    <tr><td align="center">
                      <table role="presentation" width="600" cellspacing="0" cellpadding="0" style="max-width:600px;background:#fffdf7;border-radius:16px;overflow:hidden;border:1px solid #dce5d3">
                        <tr><td style="background:#28543b;padding:24px;text-align:center;color:#fffdf7;font-size:22px;font-weight:bold">Mộc Miên Coffee</td></tr>
                        <tr><td style="padding:32px">
                          <h1 style="margin:0 0 12px;font-size:24px;color:#28543b">%s</h1>
                          <p style="line-height:1.6">%s</p>
                          <div style="margin:28px 0;padding:20px;background:#eef4e8;border:2px dashed #79a56b;border-radius:12px;text-align:center">
                            <div style="font-size:38px;font-weight:bold;letter-spacing:10px;color:#28543b">%s</div>
                          </div>
                          <p style="line-height:1.6">Mã OTP có hiệu lực trong <strong>%d phút</strong>. Không chia sẻ mã này với bất kỳ ai.</p>
                          <p style="color:#6b746c;font-size:13px">Nếu bạn không thực hiện yêu cầu này, vui lòng bỏ qua email.</p>
                        </td></tr>
                      </table>
                    </td></tr>
                  </table>
                </body></html>
                """.formatted(heading, description, otp, otpExpirationMinutes);
    }
}
