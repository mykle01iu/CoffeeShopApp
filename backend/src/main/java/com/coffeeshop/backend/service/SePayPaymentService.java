package com.coffeeshop.backend.service;

import com.coffeeshop.backend.entity.Order;
import com.coffeeshop.backend.entity.SePayTransaction;
import com.coffeeshop.backend.repository.*;
import com.coffeeshop.backend.config.VietQrProperties;
import com.coffeeshop.backend.util.VietnamTime;
import tools.jackson.databind.JsonNode;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.regex.Pattern;

@Service
public class SePayPaymentService {
    private final OrderRepository orders;
    private final SePayTransactionRepository receipts;
    private final VietQrProperties bank;
    private final LoyaltyService loyalty;
    private final JdbcTemplate jdbc;

    public SePayPaymentService(OrderRepository orders, SePayTransactionRepository receipts,
                               VietQrProperties bank, LoyaltyService loyalty, JdbcTemplate jdbc) {
        this.orders = orders; this.receipts = receipts; this.bank = bank; this.loyalty = loyalty; this.jdbc = jdbc;
    }

    @Transactional
    public void receive(JsonNode data, String raw) {
        long id = transactionId(data);
        SePayTransaction previous = receipts.findById(id).orElse(null);
        if (previous != null) { checkDuplicate(previous, raw); return; }
        // INSERT, never merge: the primary key arbitrates simultaneous delivery across instances.
        // JDBC avoids Hibernate logging payload-bearing constraint exception messages on expected duplicates.
        jdbc.update("insert into sepay_transactions (id, outcome, payload, received_at) values (?, ?, ?, ?)",
                id, "RECEIVED", raw, VietnamTime.now());
        SePayTransaction receipt = receipts.findById(id).orElseThrow();
        String code = data.path("code").asText("");
        Order order = code.matches("MM[A-F0-9]{30}") ? orders.findByPaymentCodeForUpdate(code).orElse(null) : null;
        if (order != null) receipt.setOrderId(order.getId());
        String outcome = validate(data, order, receipt.getReceivedAt());
        receipt.setOutcome(outcome);
        if (!"PAID".equals(outcome)) return;
        order.setPaymentStatus("PAID");
        order.setPaymentConfirmedAt(receipt.getReceivedAt());
        order.setPaymentConfirmedBy("SEPAY");
        order.setPaymentReference("SEPAY:" + id);
        if ("COMPLETED".equals(order.getStatus())) loyalty.earnIfEligible(order, "SEPAY");
        // Order and receipt commit together. No order status, stock or refund mutation here.
    }

    private String validate(JsonNode data, Order order, LocalDateTime now) {
        if (bank.getAccountNo() == null || bank.getAccountNo().isBlank())
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Bank account is not configured");
        if (!bank.getAccountNo().equals(data.path("accountNumber").asText())
                || !"MBBank".equalsIgnoreCase(data.path("gateway").asText())) return "WRONG_ACCOUNT";
        if (!"in".equals(data.path("transferType").asText())) return "NOT_INCOMING";
        if (order == null) return "UNKNOWN_CODE";
        String content = data.path("content").asText("");
        if (!Pattern.compile("(?<![A-Za-z0-9])" + Pattern.quote(order.getPaymentCode()) + "(?![A-Za-z0-9])")
                .matcher(content).find()) return "WRONG_CONTENT";
        if ("CANCELLED".equals(order.getStatus())) return "CANCELLED_ORDER";
        if ("PAID".equals(order.getPaymentStatus())) return "ALREADY_PAID";
        if (!"VIETQR".equals(order.getPaymentMethod()) || !"PENDING".equals(order.getPaymentStatus())) return "INVALID_STATE";
        LocalDateTime transactionTime;
        try {
            transactionTime = LocalDateTime.parse(data.path("transactionDate").asText(""),
                    DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss").withResolverStyle(ResolverStyle.STRICT));
        } catch (RuntimeException ex) { return "INVALID_DATE"; }
        if (order.getPaymentExpiresAt() == null || !now.isBefore(order.getPaymentExpiresAt())
                || !transactionTime.isBefore(order.getPaymentExpiresAt())) return "EXPIRED_ORDER";
        if (transactionTime.isBefore(order.getCreatedAt().withNano(0)) || transactionTime.isAfter(now.plusSeconds(30)))
            return "INVALID_DATE";
        JsonNode amountNode = data.path("transferAmount");
        if (!amountNode.isNumber()) return "INVALID_AMOUNT";
        BigDecimal amount = amountNode.decimalValue();
        if (amount.signum() <= 0 || amount.stripTrailingZeros().scale() > 0) return "INVALID_AMOUNT";
        int comparison = amount.compareTo(order.getTotalAmount());
        return comparison < 0 ? "UNDERPAID" : comparison > 0 ? "OVERPAID" : "PAID";
    }

    public static long transactionId(JsonNode data) {
        if (!data.isObject() || !data.path("id").isIntegralNumber() || !data.path("id").canConvertToLong()
                || data.path("id").longValue() <= 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid transaction ID");
        return data.path("id").longValue();
    }

    public static void checkDuplicate(SePayTransaction receipt, String raw) {
        if (!receipt.getPayload().equals(raw))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Transaction ID already received with different payload");
    }
}
