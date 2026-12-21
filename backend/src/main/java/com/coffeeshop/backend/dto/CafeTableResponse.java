package com.coffeeshop.backend.dto;

import java.time.LocalDateTime;

public record CafeTableResponse(Long id, Long storeId, String storeName, String tableNumber,
                                String tableName, Integer capacity, String qrCode,
                                Boolean available, String serviceStatus,
                                LocalDateTime createdAt, LocalDateTime updatedAt) { }
