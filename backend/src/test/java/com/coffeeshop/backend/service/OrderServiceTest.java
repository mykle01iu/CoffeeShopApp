package com.coffeeshop.backend.service;

import com.coffeeshop.backend.entity.Order;
import com.coffeeshop.backend.entity.Role;
import com.coffeeshop.backend.entity.User;
import com.coffeeshop.backend.repository.OrderRepository;
import com.coffeeshop.backend.repository.OrderStatusHistoryRepository;
import com.coffeeshop.backend.repository.ProductRepository;
import com.coffeeshop.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {
    @Mock private OrderRepository orderRepository;
    @Mock private ProductRepository productRepository;
    @Mock private UserRepository userRepository;
    @Mock private OrderStatusHistoryRepository historyRepository;
    @InjectMocks private OrderService orderService;

    @Test
    void adminOrderListIncludesCustomerPhoneAndKeepsOldFields() {
        when(orderRepository.findAllByOrderByCreatedAtDesc())
                .thenReturn(List.of(orderWithCustomer("0912345678")));

        var response = orderService.getAllOrders().get(0);

        assertEquals("0912345678", response.customerPhone());
        assertEquals(7L, response.userId());
        assertEquals("Customer", response.customerName());
        assertEquals("customer@example.test", response.customerEmail());
        assertEquals("PENDING", response.status());
        assertEquals(0, response.items().size());
    }

    @Test
    void adminOrderPageReturnsNullWhenCustomerHasNoPhone() {
        when(orderRepository.searchAllOrders(isNull(), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(orderWithCustomer(null))));

        var response = orderService.searchAllOrders(null, null, null, 0, 20, "createdAt", "desc");

        assertEquals(1, response.getTotalElements());
        assertNull(response.getContent().get(0).customerPhone());
        assertEquals(7L, response.getContent().get(0).userId());
    }

    @Test
    void customerOrderResponseDoesNotExposeCustomerPhone() {
        when(orderRepository.findByUser_IdOrderByCreatedAtDesc(7L))
                .thenReturn(List.of(orderWithCustomer("0912345678")));
        when(userRepository.findByEmail("customer@example.test"))
                .thenReturn(java.util.Optional.of(user("0912345678")));

        assertNull(orderService.getMyOrders("customer@example.test").get(0).customerPhone());
    }

    private static Order orderWithCustomer(String phone) {
        User user = user(phone);
        Order order = new Order(user);
        order.setId(25L);
        order.setCreatedAt(java.time.LocalDateTime.parse("2026-12-21T10:00:00"));
        return order;
    }

    private static User user(String phone) {
        return User.builder().id(7L).name("Customer").email("customer@example.test")
                .phone(phone).password("hash").role(Role.USER).build();
    }
}
