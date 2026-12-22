package com.coffeeshop.client.loyalty;

import com.coffeeshop.client.data.PointsRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Kho lưu trạng thái Thành viên & Ưu đãi trong bộ nhớ, đồng bộ từ Backend qua RemoteLoyaltySync.
 */
public final class LoyaltyStore implements LoyaltyRepository {
    private static final LoyaltyStore INSTANCE = new LoyaltyStore();

    private int beansBalance = 0;
    private volatile boolean membershipLoaded = false;
    private final List<DealItem> available = new ArrayList<>();
    private final List<DealItem> usedOrExpired = new ArrayList<>();
    private final List<DealItem> redeemable = new ArrayList<>();

    private LoyaltyStore() {
    }

    public static LoyaltyStore getInstance() {
        return INSTANCE;
    }

    @Override
    public synchronized int getBeansBalance() {
        return beansBalance;
    }

    public synchronized void setBeansBalance(int balance) {
        this.beansBalance = Math.max(0, balance);
        this.membershipLoaded = true;
    }

    public boolean isMembershipLoaded() {
        return membershipLoaded;
    }

    public synchronized void clear() {
        this.beansBalance = 0;
        this.membershipLoaded = false;
        this.available.clear();
        this.usedOrExpired.clear();
        this.redeemable.clear();
    }

    public synchronized void replaceAvailableFromServer(List<DealItem> serverList) {
        if (serverList == null) return;
        available.clear();
        available.addAll(serverList);
    }

    public synchronized void replaceUsedOrExpiredFromServer(List<DealItem> serverList) {
        if (serverList == null) return;
        usedOrExpired.clear();
        usedOrExpired.addAll(serverList);
    }

    public synchronized void replaceRedeemableFromServer(List<DealItem> serverList) {
        if (serverList == null) return;
        redeemable.clear();
        redeemable.addAll(serverList);
    }

    @Override
    public synchronized List<DealItem> getAvailableVouchers() {
        return Collections.unmodifiableList(new ArrayList<>(available));
    }

    @Override
    public synchronized List<DealItem> getUsedOrExpiredVouchers() {
        return Collections.unmodifiableList(new ArrayList<>(usedOrExpired));
    }

    @Override
    public synchronized List<DealItem> getRedeemableVouchers() {
        return Collections.unmodifiableList(new ArrayList<>(redeemable));
    }

    @Override
    public synchronized boolean redeemVoucher(DealItem item) {
        if (item == null || item.beanCost <= 0 || beansBalance < item.beanCost) {
            return false;
        }
        beansBalance -= item.beanCost;
        String uniqueCode = item.code + "_" + (available.size() + 1);
        available.add(0, new DealItem(
                uniqueCode,
                item.title,
                item.condition,
                item.expiryDate,
                item.kind,
                "MỚI",
                item.leftValue,
                item.leftUnit,
                item.shippingGroup,
                0,
                false));
        PointsRepository.addTransaction("Đổi " + item.title, -item.beanCost,
                VoucherVisual.formatDate(System.currentTimeMillis()));
        return true;
    }

    @Override
    public synchronized boolean applyPromoCode(String code) {
        if (code == null) return false;
        String clean = code.trim().toUpperCase(Locale.ROOT);
        if (clean.isEmpty()) return false;
        for (DealItem existing : available) {
            if (existing.code.equalsIgnoreCase(clean)) {
                return true;
            }
        }
        return false;
    }

    public synchronized void markUsed(String code, String usedDate) {
        if (code == null || code.trim().isEmpty()) return;
        String clean = code.trim();
        for (int i = 0; i < available.size(); i++) {
            DealItem item = available.get(i);
            if (item.code != null && item.code.equalsIgnoreCase(clean)) {
                available.remove(i);
                String expiry = usedDate != null && !usedDate.isEmpty() ? usedDate : item.expiryDate;
                usedOrExpired.add(0, new DealItem(
                        item.code, item.title, item.condition, expiry,
                        item.kind, null, item.leftValue, item.leftUnit,
                        item.shippingGroup, 0, true));
                break;
            }
        }
    }
}
