package com.coffeeshop.backend.dto;

import com.coffeeshop.backend.entity.OrderStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateOrderStatusRequest(

    @NotNull(message = "Trang thai khong duoc de trong")
    OrderStatus status,
    @Size(max = 500) String reason

) {
    public UpdateOrderStatusRequest(OrderStatus status) { this(status, null); }
}
