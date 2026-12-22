package com.coffeeshop.client.loyalty;

import androidx.annotation.Nullable;

/** Mục ưu đãi hoặc voucher đổi bằng Hạt Mộc. */
public final class DealItem {
    public final String code;
    public final String title;
    public final String condition;
    public final String expiryDate;
    public final VoucherVisual.Kind kind;
    @Nullable public final String badge;
    public final String leftValue;
    public final String leftUnit;
    public final boolean shippingGroup;
    public final int beanCost;
    public final boolean usedOrExpired;
    @Nullable public final Long userVoucherId;
    @Nullable public final Long voucherId;
    @Nullable public final String voucherType;
    public final int discountValue;
    public final int minOrder;
    @Nullable public final Integer maxDiscount;
    public final boolean eligible;
    @Nullable public final String ineligibleReason;

    public DealItem(
            String code,
            String title,
            String condition,
            String expiryDate,
            VoucherVisual.Kind kind,
            @Nullable String badge,
            String leftValue,
            String leftUnit,
            boolean shippingGroup,
            int beanCost,
            boolean usedOrExpired) {
        this(code, title, condition, expiryDate, kind, badge, leftValue, leftUnit,
                shippingGroup, beanCost, usedOrExpired, null, null, null, 0, 0, null, true, null);
    }

    public DealItem(
            String code,
            String title,
            String condition,
            String expiryDate,
            VoucherVisual.Kind kind,
            @Nullable String badge,
            String leftValue,
            String leftUnit,
            boolean shippingGroup,
            int beanCost,
            boolean usedOrExpired,
            @Nullable Long userVoucherId) {
        this(code, title, condition, expiryDate, kind, badge, leftValue, leftUnit,
                shippingGroup, beanCost, usedOrExpired, userVoucherId, null, null, 0, 0, null, true, null);
    }

    public DealItem(
            String code,
            String title,
            String condition,
            String expiryDate,
            VoucherVisual.Kind kind,
            @Nullable String badge,
            String leftValue,
            String leftUnit,
            boolean shippingGroup,
            int beanCost,
            boolean usedOrExpired,
            @Nullable Long userVoucherId,
            @Nullable Long voucherId,
            @Nullable String voucherType,
            int discountValue,
            int minOrder,
            @Nullable Integer maxDiscount,
            boolean eligible,
            @Nullable String ineligibleReason) {
        this.code = code;
        this.title = title;
        this.condition = condition;
        this.expiryDate = expiryDate;
        this.kind = kind;
        this.badge = badge;
        this.leftValue = leftValue;
        this.leftUnit = leftUnit;
        this.shippingGroup = shippingGroup;
        this.beanCost = beanCost;
        this.usedOrExpired = usedOrExpired;
        this.userVoucherId = userVoucherId;
        this.voucherId = voucherId;
        this.voucherType = voucherType;
        this.discountValue = discountValue;
        this.minOrder = minOrder;
        this.maxDiscount = maxDiscount;
        this.eligible = eligible;
        this.ineligibleReason = ineligibleReason;
    }
}
