package com.coffeeshop.client.loyalty;

import com.coffeeshop.client.data.PointsRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Dữ liệu mẫu Thành viên & Ưu đãi (120 Hạt Mộc, hạng Hạt Mầm).
 * // TODO(backend): Thay bằng API voucher, điểm thưởng và đổi điểm khi backend bổ sung endpoint.
 */
public final class DemoLoyaltyRepository implements LoyaltyRepository {
    private static final DemoLoyaltyRepository INSTANCE = new DemoLoyaltyRepository();

    private int beansBalance = 0;
    private final List<DealItem> available = new ArrayList<>();
    private final List<DealItem> usedOrExpired = new ArrayList<>();
    private final List<DealItem> redeemable = new ArrayList<>();

    private DemoLoyaltyRepository() {
        available.add(new DealItem(
                "FREESHIP",
                "Miễn phí giao hàng",
                "Đơn từ 99.000đ · Giao tận nơi",
                "31/12/2026",
                VoucherVisual.Kind.FREESHIP,
                "MỚI",
                "",
                "FREESHIP",
                true,
                0,
                false));
        available.add(new DealItem(
                "GIAM20",
                "Giáng Sinh ấm – giảm 20%",
                "Tối đa 30.000đ · Cold Brew & Syphon",
                "25/12/2026",
                VoucherVisual.Kind.PERCENT,
                "NOEL",
                "20%",
                "GIẢM",
                false,
                0,
                false));
        available.add(new DealItem(
                "BOGO2",
                "Thứ Hai đi đôi",
                "Áp dụng Nâu, Đen · tại quầy",
                "30/12/2026",
                VoucherVisual.Kind.BOGO,
                null,
                "1+1",
                "MUA 1 TẶNG 1",
                false,
                0,
                false));

        usedOrExpired.add(new DealItem(
                "VOUCHER20K",
                "Giảm 20.000đ",
                "Đã dùng cho đơn tại quầy",
                "03/11/2026",
                VoucherVisual.Kind.FIXED,
                null,
                "20K",
                "VNĐ",
                false,
                0,
                true));

        redeemable.add(new DealItem(
                "BEAN10K",
                "Voucher 10.000đ",
                "Áp dụng mọi đơn từ 35.000đ",
                "31/12/2026",
                VoucherVisual.Kind.FIXED,
                null,
                "10K",
                "VNĐ",
                false,
                30,
                false));
        redeemable.add(new DealItem(
                "BEAN25K",
                "Voucher 25.000đ",
                "Áp dụng mọi đơn từ 70.000đ",
                "31/12/2026",
                VoucherVisual.Kind.PERCENT,
                null,
                "25K",
                "VNĐ",
                false,
                70,
                false));
        redeemable.add(new DealItem(
                "BEAN45K",
                "Voucher 45.000đ",
                "Áp dụng mọi đơn từ 120.000đ",
                "31/12/2026",
                VoucherVisual.Kind.BOGO,
                null,
                "45K",
                "VNĐ",
                false,
                120,
                false));
        redeemable.add(new DealItem(
                "BEAN1LY",
                "Đổi 1 ly Nâu / Đen",
                "Size S mặc định tại app & quầy",
                "31/12/2026",
                VoucherVisual.Kind.FIXED,
                null,
                "1",
                "LY",
                false,
                150,
                false));
    }

    public static DemoLoyaltyRepository getInstance() {
        return INSTANCE;
    }

    @Override
    public synchronized int getBeansBalance() {
        return beansBalance;
    }

    public synchronized void setBeansBalance(int balance) {
        this.beansBalance = Math.max(0, balance);
    }

    public synchronized void replaceAvailableFromServer(List<DealItem> serverList) {
        if (serverList == null) return;
        available.clear();
        available.addAll(serverList);
    }

    public synchronized void replaceRedeemableFromServer(List<DealItem> serverList) {
        if (serverList == null || serverList.isEmpty()) return;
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
        if ("MOCMIEN10".equals(clean) || "NOEL10".equals(clean)) {
            for (DealItem existing : available) {
                if (existing.code.equalsIgnoreCase(clean)) {
                    return true;
                }
            }
            available.add(0, new DealItem(
                    clean,
                    "Giảm 10.000đ đơn từ 50.000đ",
                    "Mã ưu đãi nhập tay · mọi đồ uống",
                    "31/12/2026",
                    VoucherVisual.Kind.FIXED,
                    "MỚI",
                    "10K",
                    "VNĐ",
                    false,
                    0,
                    false));
            return true;
        }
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
