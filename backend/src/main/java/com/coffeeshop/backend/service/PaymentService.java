package com.coffeeshop.backend.service;

import com.coffeeshop.backend.util.VietnamTime;

import com.coffeeshop.backend.dto.ConfirmPaymentRequest;
import com.coffeeshop.backend.entity.Order;
import com.coffeeshop.backend.repository.OrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Locale;
import com.coffeeshop.backend.dto.RefundRequest;

@Service
public class PaymentService {
    private final OrderRepository orders;
    private final LoyaltyService loyaltyService;
    private final NotificationService notifications;

    public PaymentService(OrderRepository orders, LoyaltyService loyaltyService) {
        this(orders,loyaltyService,null);
    }
    @org.springframework.beans.factory.annotation.Autowired
    public PaymentService(OrderRepository orders, LoyaltyService loyaltyService, NotificationService notifications) {
        this.orders=orders;this.loyaltyService=loyaltyService;this.notifications=notifications;
    }

    @Transactional
    public void confirm(Long orderId, ConfirmPaymentRequest request, Authentication authentication) {
        requireAdmin(authentication);
        Order order = orders.findByIdForPaymentUpdate(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        String method = order.getPaymentMethod() == null ? "" : order.getPaymentMethod().trim().toUpperCase(Locale.ROOT);
        if (!"COD".equals(method) && !"VIETQR".equals(method) && !"CASH".equals(method)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment confirmation is not supported for this payment method");
        }
        String status = order.getPaymentStatus() == null ? "UNPAID" : order.getPaymentStatus().trim().toUpperCase(Locale.ROOT);
        if ("PAID".equals(status)) return;
        if (!"UNPAID".equals(status)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Payment status cannot be confirmed");
        }
        String reference = request == null || request.reference() == null ? null : request.reference().trim();
        String note = request == null || request.note() == null ? null : request.note().trim();
        if (reference != null && reference.isEmpty()) reference = null;
        if (note != null && note.isEmpty()) note = null;
        if (reference != null && reference.length() > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment reference is too long");
        if (note != null && note.length() > 500) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment note is too long");
        order.setPaymentStatus("PAID");
        order.setPaymentConfirmedAt(VietnamTime.now());
        order.setPaymentConfirmedBy(authentication.getName());
        order.setPaymentReference(reference);
        order.setPaymentNote(note);
        orders.saveAndFlush(order);
        if ("COMPLETED".equals(order.getStatus())) loyaltyService.earnIfEligible(order, authentication.getName());
        orders.saveAndFlush(order);
        if (notifications != null) notifications.create(order.getUser(),"Thanh toán đã được xác nhận","Đơn "+order.getOrderCode(),"PAYMENT","ORDER",String.valueOf(order.getId()),"PAYMENT:CONFIRM:"+order.getId());
    }

    @Transactional
    public void refund(Long orderId, RefundRequest request, Authentication authentication) {
        requireAdmin(authentication);
        if (request == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Refund request is required");
        Order order = orders.findByIdForPaymentUpdate(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        if ("REFUNDED".equalsIgnoreCase(order.getPaymentStatus()))
            return;
        if (!"PAID".equalsIgnoreCase(order.getPaymentStatus()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only PAID orders can be refunded");
        if ("CANCELLED".equalsIgnoreCase(order.getStatus()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cancelled orders cannot be refunded through this endpoint");
        if (order.getRefundIdempotencyKey()!=null) {
            if (!order.getRefundIdempotencyKey().equals(request.idempotencyKey().trim()))
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Refund idempotency key was used for another refund");
            return;
        }
        String key=request.idempotencyKey().trim();
        order.setPaymentStatus("REFUNDED");
        order.setRefundAmount(order.getTotalAmount());
        order.setRefundConfirmedAt(VietnamTime.now());
        order.setRefundConfirmedBy(authentication.getName());
        order.setRefundReference(request.refundReference()==null?null:request.refundReference().trim());
        order.setRefundReason(request.reason().trim());
        order.setRefundIdempotencyKey(key);
        loyaltyService.reverseOrderEarn(order, "Admin confirmed full refund", authentication.getName());
        orders.saveAndFlush(order);
        if (notifications != null) notifications.create(order.getUser(),"Hoàn tiền đơn hàng","Đơn "+order.getOrderCode()+" đã được xác nhận hoàn tiền","PAYMENT","ORDER",String.valueOf(order.getId()),"PAYMENT:REFUND:"+order.getId()+":"+key);
    }

    private void requireAdmin(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || authentication.getAuthorities().stream().noneMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only ADMIN can confirm payment");
        }
    }
}
