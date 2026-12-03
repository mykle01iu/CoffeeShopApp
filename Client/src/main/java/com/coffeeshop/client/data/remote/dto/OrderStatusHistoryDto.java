package com.coffeeshop.client.data.remote.dto;

public final class OrderStatusHistoryDto {
    public Long id;
    public Long orderId;
    public String fromStatus;
    public String toStatus;
    public String changedBy;
    public String changedAt;
}
