package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.security.SePayWebhookVerifier;
import com.coffeeshop.backend.service.SePayPaymentService;
import com.coffeeshop.backend.repository.SePayTransactionRepository;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.JsonNode;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
public class SePayWebhookController {
    private final SePayWebhookVerifier verifier;
    private final SePayPaymentService payments;
    private final SePayTransactionRepository receipts;
    private final JsonMapper mapper = JsonMapper.builder().build();
    public SePayWebhookController(SePayWebhookVerifier verifier, SePayPaymentService payments,
                                  SePayTransactionRepository receipts) {
        this.verifier = verifier; this.payments = payments; this.receipts = receipts;
    }

    @PostMapping(value = "/api/payments/webhook/sepay", consumes = "application/json")
    public Map<String, Boolean> receive(@RequestBody byte[] body,
            @RequestHeader(value = "X-SePay-Timestamp", required = false) String timestamp,
            @RequestHeader(value = "X-SePay-Signature", required = false) String signature) {
        if (body.length > 16000) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
        verifier.verify(body, timestamp, signature);
        JsonNode data;
        try { data = mapper.readTree(body); }
        catch (Exception ex) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid JSON"); }
        if (data == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Empty payload");
        long id = SePayPaymentService.transactionId(data);
        String raw = new String(body, StandardCharsets.UTF_8);
        try { payments.receive(data, raw); }
        catch (DataIntegrityViolationException | jakarta.persistence.PersistenceException ex) {
            // The service transaction has rolled back before checking a concurrent winner.
            var previous = receipts.findById(id).orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Please retry webhook"));
            SePayPaymentService.checkDuplicate(previous, raw);
        }
        return Map.of("success", true);
    }
}
