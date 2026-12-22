package com.coffeeshop.client.data.remote.dto;

import java.math.BigDecimal;

/** DTO cho ví voucher và đổi Hạt Mộc lấy voucher (Phase 6). */
public final class VoucherDtos {
    private VoucherDtos() { }

    public static final class UserVoucherDto {
        public Long userVoucherId;
        public Long voucherId;
        public String code;
        public String title;
        public String description;
        public String imageUrl;
        public String type;
        public BigDecimal value;
        public BigDecimal maxDiscount;
        public BigDecimal minOrder;
        public Integer beanCost;
        public String tierRequired;
        public String startAt;
        public String expiresAt;
        public String status;
        public String source;
        public Long usedOrderId;
        public Boolean eligible;
        public String ineligibleReason;
        public String claimedAt;
        public String usedAt;
    }

    public static final class RedeemableVoucherDto {
        public Long id;
        public Long voucherId;
        public String code;
        public String title;
        public String description;
        public String type;
        public BigDecimal value;
        public BigDecimal maxDiscount;
        public BigDecimal minOrder;
        public Integer beanCost;
        public String expiresAt;
        public Boolean eligible;
        public String ineligibleReason;
    }

    public static final class ClaimVoucherRequestDto {
        public String code;

        public ClaimVoucherRequestDto(String code) {
            this.code = code;
        }
    }

    public static final class RedeemVoucherRequestDto {
        public Long voucherId;

        public RedeemVoucherRequestDto(Long voucherId) {
            this.voucherId = voucherId;
        }
    }
}
