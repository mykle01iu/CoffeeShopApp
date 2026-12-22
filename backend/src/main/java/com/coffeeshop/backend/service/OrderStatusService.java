package com.coffeeshop.backend.service;

import com.coffeeshop.backend.dto.OrderStatusHistoryResponse;
import com.coffeeshop.backend.util.TimestampMapper;
import com.coffeeshop.backend.dto.UpdateOrderStatusRequest;
import com.coffeeshop.backend.entity.Order;
import com.coffeeshop.backend.entity.OrderStatus;
import com.coffeeshop.backend.entity.OrderStatusHistory;
import com.coffeeshop.backend.repository.OrderRepository;
import com.coffeeshop.backend.repository.OrderStatusHistoryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
public class OrderStatusService {
    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final CafeTableService tableService;
    private final LoyaltyService loyaltyService;
    private final VoucherService voucherService;
    private final NotificationService notifications;

    @org.springframework.beans.factory.annotation.Autowired
    public OrderStatusService(OrderRepository orderRepository, OrderStatusHistoryRepository historyRepository,
                              CafeTableService tableService, LoyaltyService loyaltyService,VoucherService voucherService,
                              NotificationService notifications) {
        this.orderRepository = orderRepository;
        this.historyRepository = historyRepository;
        this.tableService = tableService;
        this.loyaltyService = loyaltyService;
        this.voucherService = voucherService;
        this.notifications = notifications;
    }

    public OrderStatusService(OrderRepository orderRepository,OrderStatusHistoryRepository historyRepository,
                              CafeTableService tableService,LoyaltyService loyaltyService) {
        this(orderRepository,historyRepository,tableService,loyaltyService,null,null);
    }

    @Transactional
    public OrderStatusHistoryResponse updateStatus(Long orderId, UpdateOrderStatusRequest request,
                                                   Authentication authentication) {
        if (!isAdmin(authentication)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only ADMIN can update order status");
        if (request == null || request.status() == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status is required");
        Order order = orderRepository.findByIdForStatusUpdate(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        OrderStatus current;
        try { current = OrderStatus.valueOf(order.getStatus()); }
        catch (RuntimeException ex) { throw new ResponseStatusException(HttpStatus.CONFLICT, "Current order status is invalid"); }
        OrderStatus next = request.status();
        String reason = request.reason() == null ? null : request.reason().trim();
        if (reason != null && reason.isEmpty()) reason = null;
        if (next == OrderStatus.CANCELLED && reason == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A cancellation reason is required");
        if (next != OrderStatus.CANCELLED && reason != null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reason is only accepted when cancelling an order");
        if (!current.canTransitionTo(next, order.getFulfillment()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Transition from " + current + " to " + next + " is not allowed for this order");

        order.setStatus(next.name());
        if (next == OrderStatus.CANCELLED) order.setCancelReason(reason);
        orderRepository.saveAndFlush(order);
        if (next == OrderStatus.CANCELLED && voucherService != null) voucherService.restoreForCancelledOrder(order);
        if (next == OrderStatus.COMPLETED) loyaltyService.earnIfEligible(order, authentication.getName());
        orderRepository.saveAndFlush(order);
        if (order.getTableId() != null && (next == OrderStatus.COMPLETED || next == OrderStatus.CANCELLED))
            tableService.refreshStatus(order.getTableId());
        OrderStatusHistory saved = historyRepository.saveAndFlush(
                new OrderStatusHistory(order, current.name(), next.name(), authentication.getName()));
        if (notifications != null) {
            String title;
            if (next == OrderStatus.CONFIRMED) title = "Đơn hàng đã được xác nhận";
            else if (next == OrderStatus.PREPARING) title = "Đơn hàng đang pha chế";
            else if (next == OrderStatus.DELIVERING) title = "Đơn hàng đang giao";
            else if (next == OrderStatus.READY) title = "Đơn hàng sẵn sàng nhận";
            else if (next == OrderStatus.COMPLETED) title = "Đơn hàng hoàn thành";
            else if (next == OrderStatus.CANCELLED) title = "Đơn hàng đã bị hủy";
            else title = null;
            if (title != null) notifications.create(order.getUser(), title, "Đơn " + order.getOrderCode(),
                    "ORDER", "ORDER", String.valueOf(order.getId()), "ORDER:STATUS:"+order.getId()+":"+next.name());
        }
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<OrderStatusHistoryResponse> getHistory(Long orderId, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated())
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication is required");
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        boolean owner = order.getUser().getEmail().equalsIgnoreCase(authentication.getName());
        if (!isAdmin(authentication) && !owner)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot view another user's order history");
        return historyRepository.findByOrder_IdOrderByChangedAtAscIdAsc(orderId).stream().map(this::toResponse).toList();
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication != null && authentication.isAuthenticated()
                && authentication.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
    private OrderStatusHistoryResponse toResponse(OrderStatusHistory history) {
        return new OrderStatusHistoryResponse(history.getId(), history.getOrder().getId(), history.getFromStatus(),
                history.getToStatus(), history.getChangedBy(), TimestampMapper.toOffsetDateTime(history.getChangedAt()));
    }
}
