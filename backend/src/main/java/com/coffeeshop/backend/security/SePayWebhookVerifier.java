package com.coffeeshop.backend.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.HexFormat;

/** Verifies SePay's timestamp.raw-body HMAC before any payload is processed. */
@Component
public class SePayWebhookVerifier {
    private final String secret;
    private final Clock clock;

    @org.springframework.beans.factory.annotation.Autowired
    public SePayWebhookVerifier(@Value("${mocmien.payment.sepay.webhook-secret:}") String secret) {
        this(secret, Clock.systemUTC());
    }

    SePayWebhookVerifier(String secret, Clock clock) {
        this.secret = secret;
        this.clock = clock;
    }

    public void verify(byte[] body, String timestamp, String signature) {
        if (secret == null || secret.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Webhook is not configured");
        }
        if (body == null || timestamp == null || !timestamp.matches("[0-9]{1,12}")
                || signature == null || !signature.matches("sha256=[0-9a-fA-F]{64}")) {
            throw unauthorized();
        }
        long seconds = Long.parseLong(timestamp);
        long now = clock.instant().getEpochSecond();
        if (seconds < now - 300 || seconds > now + 300) throw unauthorized();
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            mac.update((timestamp + ".").getBytes(StandardCharsets.US_ASCII));
            byte[] expected = mac.doFinal(body);
            if (!MessageDigest.isEqual(expected, HexFormat.of().parseHex(signature.substring(7)))) {
                throw unauthorized();
            }
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Webhook verification unavailable", ex);
        }
    }

    private ResponseStatusException unauthorized() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid webhook authentication");
    }
}
