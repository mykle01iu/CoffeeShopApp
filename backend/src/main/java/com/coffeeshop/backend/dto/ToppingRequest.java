package com.coffeeshop.backend.dto;

import java.math.BigDecimal;

public record ToppingRequest(
    String name,
    String description,
    BigDecimal price,
    Boolean available
) {}
