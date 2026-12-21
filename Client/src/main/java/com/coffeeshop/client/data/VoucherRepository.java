// Dữ liệu mẫu tĩnh – giữ trong code, sẽ chuyển sang backend sau.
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

    private static final List<Voucher> MOCK_VOUCHERS = new ArrayList<>();

    static {
        MOCK_VOUCHERS.add(new Voucher("GIAM20", "Giáng Sinh ấm – giảm 20%", "Tối đa 30.000đ · Cold Brew & Syphon", "HSD 25/12/2026", R.drawable.ic_favorite_border, VoucherStatus.ACTIVE, VoucherType.PERCENT, 20, 0, 30000, false, null));
        MOCK_VOUCHERS.add(new Voucher("FREESHIP", "Miễn phí giao hàng", "Đơn từ 99.000đ · Giao tận nơi", "HSD 31/12/2026", R.drawable.ic_nav_cup, VoucherStatus.ACTIVE, VoucherType.FREESHIP, 0, 99000, null, false, null));
        MOCK_VOUCHERS.add(new Voucher("VOUCHER20K", "Giảm 20.000đ", "Đổi từ 50 điểm tích lũy", "Đã dùng 03/11/2026", R.drawable.ic_orders, VoucherStatus.USED, VoucherType.FIXED, 20000, 0, null, false, "03/11/2026"));
        MOCK_VOUCHERS.add(new Voucher("WELCOME7", "Giảm 7.000đ", "Quà chào mừng thành viên", "Hết hạn 31/10/2026", R.drawable.ic_splash_cup, VoucherStatus.EXPIRED, VoucherType.FIXED, 7000, 0, null, false, null));
    }

    public static List<Voucher> getAllVouchers() {
        return Collections.unmodifiableList(MOCK_VOUCHERS);
    }

    public static List<Voucher> getVouchersByStatus(VoucherStatus status) {
        List<Voucher> result = new ArrayList<>();
        if (status == VoucherStatus.ACTIVE) {
            java.util.Set<String> seen = new java.util.HashSet<>();
            for (DealItem d : DemoLoyaltyRepository.getInstance().getAvailableVouchers()) {
                Voucher mapped = fromDealItem(d, VoucherStatus.ACTIVE);
                if (mapped != null && seen.add(mapped.code.toUpperCase(Locale.ROOT))) {
                    result.add(mapped);
                }
            }
            for (Voucher v : MOCK_VOUCHERS) {
                if (v.status == VoucherStatus.ACTIVE && seen.add(v.code.toUpperCase(Locale.ROOT))) {
                    result.add(v);
                }
            }
            return Collections.unmodifiableList(result);
        }
        for (Voucher v : MOCK_VOUCHERS) {
            if (v.status == status) {
                result.add(v);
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
        for (Voucher v : MOCK_VOUCHERS) {
            if (v.code.equalsIgnoreCase(clean)) {
                return v;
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
        for (int i = 0; i < MOCK_VOUCHERS.size(); i++) {
            Voucher v = MOCK_VOUCHERS.get(i);
            if (v.code.equalsIgnoreCase(code.trim())) {
                String note = "Đã dùng " + (date != null ? date : "");
                Voucher updated = new Voucher(v.code, v.title, v.condition, note, v.iconRes, VoucherStatus.USED, v.type, v.value, v.minOrder, v.maxDiscount, v.firstOrderOnly, date);
                MOCK_VOUCHERS.set(i, updated);
                break;
            }
        }
        clearSelectedVoucherCode(context);
    }

    public static void restore(Context context, String code) {
        if (code == null) return;
        for (int i = 0; i < MOCK_VOUCHERS.size(); i++) {
            Voucher v = MOCK_VOUCHERS.get(i);
            if (v.code.equalsIgnoreCase(code.trim())) {
                String note = "HSD 30/11/2026";
                Voucher updated = new Voucher(v.code, v.title, v.condition, note, v.iconRes, VoucherStatus.ACTIVE, v.type, v.value, v.minOrder, v.maxDiscount, v.firstOrderOnly, null);
                MOCK_VOUCHERS.set(i, updated);
                break;
            }
        }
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
