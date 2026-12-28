
package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.dto.CreateOrderRequest;
import com.coffeeshop.backend.dto.OrderResponse;
import com.coffeeshop.backend.dto.OrderPreviewResponse;
import com.coffeeshop.backend.dto.CancelOrderRequest;
import com.coffeeshop.backend.dto.OrderReviewRequest;
import com.coffeeshop.backend.dto.OrderReviewResponse;
import com.coffeeshop.backend.service.OrderService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.math.BigDecimal;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    // 1. Tao don hang
    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(
            @Valid @RequestBody CreateOrderRequest request,
            @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey,
            @RequestHeader(name = "X-Confirmed-Shipping-Fee", required = false) BigDecimal confirmedShippingFee,
            @RequestHeader(name = "X-Confirmed-Total-Amount", required = false) BigDecimal confirmedTotalAmount,
            Authentication authentication) {

        OrderResponse response = orderService.createOrder(
                authentication.getName(),
                request,
                idempotencyKey, confirmedShippingFee, confirmedTotalAmount
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/preview")
    public ResponseEntity<OrderPreviewResponse> preview(@Valid @RequestBody CreateOrderRequest request,
                                                        Authentication authentication) {
        return ResponseEntity.ok(orderService.preview(authentication.getName(), request));
    }

    // 2. Lay don hang cua user dang dang nhap
    @GetMapping("/my")
    public ResponseEntity<List<OrderResponse>> getMyOrders(
            Authentication authentication) {

        List<OrderResponse> orders =
                orderService.getMyOrders(
                        authentication.getName()
                );

        return ResponseEntity.ok(orders);
    }

    @GetMapping("/my/page")
    public ResponseEntity<Page<OrderResponse>> getMyOrdersPage(
            Authentication authentication,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String direction) {
        return ResponseEntity.ok(orderService.getMyOrdersPage(authentication.getName(),
                page, size, sortBy, direction));
    }

    @GetMapping("/my/{id}")
    public ResponseEntity<OrderResponse> getMyOrder(@PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(orderService.getMyOrder(authentication.getName(), id));
    }

    @PostMapping("/my/{id}/cancel")
    public ResponseEntity<OrderResponse> cancel(@PathVariable Long id,
                                                @RequestBody(required = false) @Valid CancelOrderRequest request,
                                                Authentication authentication) {
        return ResponseEntity.ok(orderService.cancel(authentication.getName(), id, request));
    }

    @PostMapping("/my/{id}/reorder")
    public ResponseEntity<OrderResponse> reorder(@PathVariable Long id,
                                                 @RequestHeader(name = "Idempotency-Key", required = false) String idempotencyKey,
                                                 @RequestHeader(name = "X-Confirmed-Shipping-Fee", required = false) BigDecimal confirmedShippingFee,
                                                 @RequestHeader(name = "X-Confirmed-Total-Amount", required = false) BigDecimal confirmedTotalAmount,
                                                 Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(orderService.reorder(authentication.getName(), id, idempotencyKey,
                        confirmedShippingFee, confirmedTotalAmount));
    }

    @PostMapping("/my/{id}/review")
    public ResponseEntity<OrderReviewResponse> review(@PathVariable Long id,
                                                @Valid @RequestBody OrderReviewRequest request,
                                                Authentication authentication) {
        return ResponseEntity.ok(orderService.review(authentication.getName(), id, request));
    }

    // 3. Admin lay tat ca don hang
    @GetMapping("/admin")
    public ResponseEntity<List<OrderResponse>> getAllOrders() {

        return ResponseEntity.ok(
                orderService.getAllOrders()
        );
    }

    @GetMapping("/admin/page")
    public ResponseEntity<Page<OrderResponse>> searchAllOrders(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String direction) {
        return ResponseEntity.ok(orderService.searchAllOrders(status, fromDate, toDate,
                page, size, sortBy, direction));
    }

    @GetMapping("/admin/{id}")
    public ResponseEntity<OrderResponse> getAdminOrder(@PathVariable Long id) {
        return ResponseEntity.ok(orderService.getAdminOrder(id));
    }

    @GetMapping("/admin/by-code/{orderCode}")
    public ResponseEntity<OrderResponse> getAdminOrderByCode(@PathVariable String orderCode) {
        return ResponseEntity.ok(orderService.getAdminOrderByCode(orderCode));
    }
}
