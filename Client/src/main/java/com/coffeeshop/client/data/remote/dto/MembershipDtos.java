package com.coffeeshop.client.data.remote.dto;

import java.math.BigDecimal;

/** DTO cho thành viên, Hạt Mộc và hạng thành viên (Phase 5). */
public final class MembershipDtos {
    private MembershipDtos() { }

    public static final class MembershipDto {
        public String memberCode;
        public String memberQrContent;
        public Integer beanBalance;
        public Integer tierQualifyingBeans;
        public String tier;
        public String tierName;
        public String nextTier;
        public String nextTierName;
        public Integer beansToNext;
        public Double progress;
        public String tierSince;
        public BenefitsDto benefits;
    }

    public static final class BenefitsDto {
        public BigDecimal earnMultiplier;
        public Integer discountPercent;
        public Integer freeShipPerMonth;
    }

    public static final class BeanHistoryItemDto {
        public Long id;
        public Long orderId;
        public Integer amount;
        public Integer balanceBefore;
        public Integer balanceAfter;
        public String type;
        public String referenceId;
        public String note;
        public String performedBy;
        public String createdAt;
    }

    public static final class TierInfoDto {
        public String tier;
        public String tierName;
        public Integer minBeans;
        public BenefitsDto benefits;
    }
}
