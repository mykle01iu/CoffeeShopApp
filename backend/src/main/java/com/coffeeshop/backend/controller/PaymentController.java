package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.dto.ConfirmPaymentRequest;
import com.coffeeshop.backend.dto.RefundRequest;
import com.coffeeshop.backend.dto.OrderResponse;
import com.coffeeshop.backend.service.OrderService;
import com.coffeeshop.backend.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class PaymentController {
    private final PaymentService paymentService;
    private final OrderService orderService;

    private final com.coffeeshop.backend.service.PaymentInformationService information;

    @GetMapping("/{id}/payment")
    public com.coffeeshop.backend.service.PaymentInformationService.Information information(
            @PathVariable Long id, Authentication authentication) {
        return information.get(id, authentication);
    }

    public PaymentController(PaymentService paymentService, OrderService orderService,
                             com.coffeeshop.backend.service.PaymentInformationService information) {
        this.paymentService = paymentService;
        this.orderService = orderService;
        this.information = information;
    }

    @PostMapping("/{id}/payment/confirm")
    public ResponseEntity<OrderResponse> confirm(@PathVariable Long id,
                                                 @Valid @RequestBody(required = false) ConfirmPaymentRequest request,
                                                 Authentication authentication) {
        paymentService.confirm(id, request, authentication);
        return ResponseEntity.ok(orderService.getAdminOrder(id));
    }

    @PostMapping("/{id}/payment/refund")
    public ResponseEntity<OrderResponse> refund(@PathVariable Long id,
                                                @Valid @RequestBody RefundRequest request,
                                                Authentication authentication) {
        paymentService.refund(id, request, authentication);
        return ResponseEntity.ok(orderService.getAdminOrder(id));
    }
}
