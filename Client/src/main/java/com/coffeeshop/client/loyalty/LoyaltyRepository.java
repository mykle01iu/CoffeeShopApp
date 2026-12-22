package com.coffeeshop.client.loyalty;

import java.util.List;

/** Giao diện dữ liệu Thành viên & Ưu đãi để dễ thay bằng API backend khi có. */
public interface LoyaltyRepository {
    int getBeansBalance();

    List<DealItem> getAvailableVouchers();

    List<DealItem> getUsedOrExpiredVouchers();

    List<DealItem> getRedeemableVouchers();

    boolean redeemVoucher(DealItem item);

    boolean applyPromoCode(String code);
}
