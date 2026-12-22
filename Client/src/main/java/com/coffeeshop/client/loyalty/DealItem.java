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
                shippingGroup, beanCost, usedOrExpired, null);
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
    }
}
