package com.coffeeshop.backend.service;

import com.coffeeshop.backend.config.VietQrProperties;
import com.coffeeshop.backend.repository.OrderRepository;
import com.coffeeshop.backend.util.VietnamTime;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
public class PaymentInformationService {
    private final OrderRepository orders;
    private final VietQrService qr;
    private final VietQrProperties bank;
    public PaymentInformationService(OrderRepository orders, VietQrService qr, VietQrProperties bank) {
        this.orders = orders; this.qr = qr; this.bank = bank;
    }
    @Transactional(readOnly = true)
    public Information get(Long id, Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        var order = orders.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        boolean admin = auth.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        if (!admin && !order.getUser().getEmail().equalsIgnoreCase(auth.getName()))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        boolean expired = order.getPaymentExpiresAt() != null && !VietnamTime.now().isBefore(order.getPaymentExpiresAt());
        boolean payable = "PENDING".equals(order.getPaymentStatus()) && !expired && !"CANCELLED".equals(order.getStatus());
        return new Information(id, order.getPaymentMethod(), order.getPaymentStatus(), order.getStatus(),
                order.getTotalAmount(), order.getPaymentCode(), order.getPaymentExpiresAt(), expired, payable,
                bank.getBankId(), bank.getAccountNo(), bank.getAccountName(),
                payable ? qr.imageUrl(order.getPaymentCode(), order.getTotalAmount()) : null);
    }
    public record Information(Long orderId, String paymentMethod, String paymentStatus, String orderStatus,
            BigDecimal amount, String paymentCode, LocalDateTime expiresAt, boolean expired, boolean payable,
            String bankId, String accountNumber, String accountName, String vietQrUrl) { }
}
