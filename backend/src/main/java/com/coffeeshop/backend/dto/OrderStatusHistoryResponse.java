package com.coffeeshop.backend.dto;

import java.time.OffsetDateTime;

public record OrderStatusHistoryResponse(

    Long id,
    Long orderId,
    String fromStatus,
    String toStatus,
    String changedBy,
    OffsetDateTime changedAt

) {}
