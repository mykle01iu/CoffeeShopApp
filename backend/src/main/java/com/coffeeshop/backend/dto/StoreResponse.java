package com.coffeeshop.backend.dto;

import java.time.LocalDateTime;
import java.time.LocalTime;

public record StoreResponse(Long id, String code, String name, String address, String phone,
                            LocalTime openingTime, LocalTime closingTime, Boolean isOpen,
                            Boolean available, LocalDateTime createdAt, LocalDateTime updatedAt) { }
