package com.coffeeshop.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MembershipResponse(String memberCode, String memberQrContent, Long beanBalance,
                                 Long tierQualifyingBeans, String tier, String tierName,
                                 String nextTier, String nextTierName, Long beansToNext,
                                 BigDecimal progress, LocalDateTime tierSince,
                                 TierBenefitsResponse benefits) { }
