package com.coffeeshop.backend.dto;

import java.math.BigDecimal;

public record TierBenefitsResponse(BigDecimal earnMultiplier, BigDecimal discountPercent,
                                   Integer freeShipPerMonth, Long keepBeans) { }
