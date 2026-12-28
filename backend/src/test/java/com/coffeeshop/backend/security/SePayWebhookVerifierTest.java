package com.coffeeshop.backend.security;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HexFormat;
import static org.junit.jupiter.api.Assertions.*;

class SePayWebhookVerifierTest {
    private static final String SECRET = "test-only-webhook-secret";
    private static final long NOW = 1800000000L;
    private final SePayWebhookVerifier verifier = new SePayWebhookVerifier(SECRET,
            Clock.fixed(Instant.ofEpochSecond(NOW), ZoneOffset.UTC));

    private String sign(byte[] body, String timestamp) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        mac.update((timestamp + ".").getBytes(StandardCharsets.UTF_8));
        return "sha256=" + HexFormat.of().formatHex(mac.doFinal(body));
    }

    @Test void acceptsOriginalBytesAndRejectsTampering() throws Exception {
        byte[] body = "{\"id\": 42}".getBytes(StandardCharsets.UTF_8);
        String timestamp = Long.toString(NOW);
        String signature = sign(body, timestamp);
        assertDoesNotThrow(() -> verifier.verify(body, timestamp, signature));
        assertEquals(401, assertThrows(ResponseStatusException.class,
                () -> verifier.verify("{\"id\":43}".getBytes(StandardCharsets.UTF_8), timestamp, signature))
                .getStatusCode().value());
    }

    @Test void rejectsStaleAndFutureSignedRequests() throws Exception {
        byte[] body = "{}".getBytes(StandardCharsets.UTF_8);
        for (long offset : new long[]{-301, 301}) {
            String timestamp = Long.toString(NOW + offset);
            String signature = sign(body, timestamp);
            assertThrows(ResponseStatusException.class, () -> verifier.verify(body, timestamp, signature));
        }
    }

    @Test void failsClosedForMissingSecretOrHeaders() {
        assertEquals(503, assertThrows(ResponseStatusException.class,
                () -> new SePayWebhookVerifier("").verify(new byte[0], null, null)).getStatusCode().value());
        assertEquals(401, assertThrows(ResponseStatusException.class,
                () -> verifier.verify(new byte[0], null, null)).getStatusCode().value());
    }
}
