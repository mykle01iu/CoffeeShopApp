package com.coffeeshop.backend.dto;

import java.math.BigDecimal;

public record ProductSizeRequest(
    String size,
    BigDecimal priceAddition
) {}
