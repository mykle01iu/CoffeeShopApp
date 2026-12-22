package com.coffeeshop.backend.service;

import com.coffeeshop.backend.dto.ConfirmPaymentRequest;
import com.coffeeshop.backend.dto.RefundRequest;
import com.coffeeshop.backend.entity.Order;
import com.coffeeshop.backend.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class PaymentServiceTest {
    @Test
    void adminConfirmsCompletedCodAndTriggersEligibleLoyalty() {
        OrderRepository orders = mock(OrderRepository.class);
        LoyaltyService loyalty = mock(LoyaltyService.class);
        Order order = new Order();
        order.setId(42L);
        order.setPaymentMethod("COD");
        order.setPaymentStatus("UNPAID");
        order.setStatus("COMPLETED");
        when(orders.findByIdForPaymentUpdate(42L)).thenReturn(Optional.of(order));

        PaymentService service = new PaymentService(orders, loyalty);
        service.confirm(42L, new ConfirmPaymentRequest("COD-REF", "Received"), admin());

        assertEquals("PAID", order.getPaymentStatus());
        assertEquals("COD-REF", order.getPaymentReference());
        verify(loyalty).earnIfEligible(order, "admin@example.test");
        verify(orders, times(2)).saveAndFlush(order);
    }

    @Test
    void alreadyPaidOrderIsIdempotent() {
        OrderRepository orders = mock(OrderRepository.class);
        LoyaltyService loyalty = mock(LoyaltyService.class);
        Order order = new Order();
        order.setId(42L);
        order.setPaymentMethod("VIETQR");
        order.setPaymentStatus("PAID");
        when(orders.findByIdForPaymentUpdate(42L)).thenReturn(Optional.of(order));

        new PaymentService(orders, loyalty).confirm(42L, null, admin());

        verify(orders, never()).saveAndFlush(order);
        verifyNoInteractions(loyalty);
    }

    @Test
    void adminRefundsPaidOrderOnceAndReversesLoyalty() {
        OrderRepository orders = mock(OrderRepository.class);
        LoyaltyService loyalty = mock(LoyaltyService.class);
        Order order = new Order();
        order.setId(42L);
        order.setPaymentStatus("PAID");
        order.setStatus("COMPLETED");
        order.setTotalAmount(java.math.BigDecimal.valueOf(99000));
        when(orders.findByIdForPaymentUpdate(42L)).thenReturn(Optional.of(order));

        new PaymentService(orders, loyalty).refund(42L,
                new RefundRequest("Customer cancelled","BANK-REF","refund-42"), admin());

        assertEquals("REFUNDED", order.getPaymentStatus());
        assertEquals(java.math.BigDecimal.valueOf(99000), order.getRefundAmount());
        verify(loyalty).reverseOrderEarn(order,"Admin confirmed full refund","admin@example.test");
        verify(orders).saveAndFlush(order);
    }

    private UsernamePasswordAuthenticationToken admin() {
        return new UsernamePasswordAuthenticationToken("admin@example.test", "n/a",
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }
}
