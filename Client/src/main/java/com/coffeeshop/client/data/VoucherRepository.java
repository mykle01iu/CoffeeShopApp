// Quản lý voucher của khách hàng – đồng bộ từ Backend/Admin qua DemoLoyaltyRepository.
package com.coffeeshop.client.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.coffeeshop.client.R;
import com.coffeeshop.client.loyalty.DealItem;
import com.coffeeshop.client.loyalty.DemoLoyaltyRepository;
import com.coffeeshop.client.loyalty.VoucherVisual;
import com.coffeeshop.client.model.Voucher;
import com.coffeeshop.client.model.VoucherStatus;
import com.coffeeshop.client.model.VoucherType;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class VoucherRepository {
    private static final String PREF_NAME = "moc_mien_vouchers_store";
    private static final String KEY_SELECTED = "selected_voucher_code";

    private VoucherRepository() { }

    public static List<Voucher> getAllVouchers() {
        List<Voucher> all = new ArrayList<>();
        all.addAll(getVouchersByStatus(VoucherStatus.ACTIVE));
        all.addAll(getVouchersByStatus(VoucherStatus.USED));
        return Collections.unmodifiableList(all);
    }

    public static List<Voucher> getVouchersByStatus(VoucherStatus status) {
        List<Voucher> result = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();
        if (status == VoucherStatus.ACTIVE) {
            for (DealItem d : DemoLoyaltyRepository.getInstance().getAvailableVouchers()) {
                Voucher mapped = fromDealItem(d, VoucherStatus.ACTIVE);
                if (mapped != null && seen.add(mapped.code.toUpperCase(Locale.ROOT))) {
                    result.add(mapped);
                }
            }
            return Collections.unmodifiableList(result);
        }
        if (status == VoucherStatus.USED) {
            for (DealItem d : DemoLoyaltyRepository.getInstance().getUsedOrExpiredVouchers()) {
                Voucher mapped = fromDealItem(d, VoucherStatus.USED);
                if (mapped != null && seen.add(mapped.code.toUpperCase(Locale.ROOT))) {
                    result.add(mapped);
                }
            }
        }
        return Collections.unmodifiableList(result);
    }

    public static int getVoucherCount(VoucherStatus status) {
        return getVouchersByStatus(status).size();
    }

    public static int getActiveCount() {
        return getVoucherCount(VoucherStatus.ACTIVE);
    }

    public static Voucher getVoucherByCode(String code) {
        if (code == null || code.trim().isEmpty()) return null;
        String clean = code.trim();
        for (DealItem d : DemoLoyaltyRepository.getInstance().getAvailableVouchers()) {
            if (d.code != null && d.code.equalsIgnoreCase(clean)) {
                return fromDealItem(d, VoucherStatus.ACTIVE);
            }
        }
        for (DealItem d : DemoLoyaltyRepository.getInstance().getUsedOrExpiredVouchers()) {
            if (d.code != null && d.code.equalsIgnoreCase(clean)) {
                return fromDealItem(d, VoucherStatus.USED);
            }
        }
        return null;
    }

    public static Long getUserVoucherId(String code) {
        if (code == null || code.trim().isEmpty()) return null;
        String clean = code.trim();
        for (DealItem d : DemoLoyaltyRepository.getInstance().getAvailableVouchers()) {
            if (d.code != null && d.code.equalsIgnoreCase(clean) && d.userVoucherId != null && d.userVoucherId > 0) {
                return d.userVoucherId;
            }
        }
        return null;
    }

    private static Voucher fromDealItem(DealItem d, VoucherStatus status) {
        if (d == null || d.code == null) return null;
        String code = d.code.trim().toUpperCase(Locale.ROOT);
        VoucherType type = VoucherType.FIXED;
        int value = 15000;
        int minOrder = 0;
        Integer maxDiscount = null;
        boolean firstOrderOnly = false;

        if ("FREESHIP".equals(code) || d.kind == VoucherVisual.Kind.FREESHIP) {
            type = VoucherType.FREESHIP;
            value = 0;
            minOrder = 99000;
        } else if ("GIAM20".equals(code)) {
            type = VoucherType.PERCENT;
            value = 20;
            maxDiscount = 30000;
        } else if (code.startsWith("BEAN10K")) {
            type = VoucherType.FIXED;
            value = 10000;
            minOrder = 35000;
        } else if (code.startsWith("BEAN25K")) {
            type = VoucherType.FIXED;
            value = 25000;
            minOrder = 70000;
        } else if (code.startsWith("BEAN45K")) {
            type = VoucherType.FIXED;
            value = 45000;
            minOrder = 120000;
        } else if (code.startsWith("BEAN1LY") || "BOGO2".equals(code)) {
            type = VoucherType.FIXED;
            value = 39000;
        } else if (d.leftValue != null) {
            String lv = d.leftValue.trim().toUpperCase(Locale.ROOT);
            try {
                if (lv.endsWith("%")) {
                    type = VoucherType.PERCENT;
                    value = Integer.parseInt(lv.replace("%", "").trim());
                } else if (lv.endsWith("K")) {
                    type = VoucherType.FIXED;
                    value = Integer.parseInt(lv.replace("K", "").trim()) * 1000;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        String note = d.expiryDate != null && !d.expiryDate.isEmpty()
                ? "HSD " + d.expiryDate : "";
        return new Voucher(code, d.title, d.condition, note,
                R.drawable.ic_nav_voucher_line, status, type, value,
                minOrder, maxDiscount, firstOrderOnly, null);
    }

    public static boolean isFirstOrder(Context context) {
        return OrderRepository.getOrders(context).isEmpty();
    }

    public static String validate(Context context, String code, int subtotal) {
        Voucher v = getVoucherByCode(code);
        if (v == null) return "Mã không tồn tại";
        if (v.status == VoucherStatus.USED) return "Mã đã dùng";
        if (v.status == VoucherStatus.EXPIRED) return "Mã đã hết hạn";
        if (v.firstOrderOnly && !isFirstOrder(context)) return "Mã chỉ dùng cho đơn đầu tiên";
        if (subtotal < v.minOrder) {
            String minStr = NumberFormat.getIntegerInstance(new Locale("vi", "VN")).format(v.minOrder) + "đ";
            return "Cần đơn từ " + minStr + " để dùng mã này";
        }
        return null; // Valid!
    }

    public static int calculateDiscount(Voucher voucher, int subtotal, int shippingFee) {
        if (voucher == null) return 0;
        if (voucher.type == VoucherType.PERCENT) {
            int discount = (int) (subtotal * (voucher.value / 100.0f));
            if (voucher.maxDiscount != null && discount > voucher.maxDiscount) {
                discount = voucher.maxDiscount;
            }
            return Math.min(discount, subtotal);
        } else if (voucher.type == VoucherType.FIXED) {
            return Math.min(voucher.value, subtotal);
        } else if (voucher.type == VoucherType.FREESHIP) {
            return shippingFee;
        }
        return 0;
    }

    public static void markUsed(Context context, String code, String date) {
        if (code == null) return;
        DemoLoyaltyRepository.getInstance().markUsed(code, date);
        clearSelectedVoucherCode(context);
    }

    public static void restore(Context context, String code) {
        // Voucher được đồng bộ lại từ Backend/Admin khi tải lại dữ liệu.
    }

    public static String getSelectedVoucherCode(Context context) {
        if (context == null) return null;
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).getString(KEY_SELECTED, null);
    }

    public static void setSelectedVoucherCode(Context context, String code) {
        if (context == null) return;
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().putString(KEY_SELECTED, code).apply();
    }

    public static void clearSelectedVoucherCode(Context context) {
        if (context == null) return;
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().remove(KEY_SELECTED).apply();
    }
}
