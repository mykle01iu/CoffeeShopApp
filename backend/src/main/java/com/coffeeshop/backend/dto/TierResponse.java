package com.coffeeshop.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TierResponse(Long id, String code, String name, Long minBeans, Long keepBeans,
                           BigDecimal earnMultiplier, BigDecimal discountPercent, Integer freeShipPerMonth,
                           String description, Integer sortOrder, Boolean available,
                           LocalDateTime createdAt, LocalDateTime updatedAt) { }
