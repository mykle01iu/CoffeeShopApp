package com.coffeeshop.backend.dto;

public record ResolvedTableResponse(Long tableId, Long storeId, String storeName,
                                    String tableNumber, String tableName, Integer capacity,
                                    String serviceStatus) { }
