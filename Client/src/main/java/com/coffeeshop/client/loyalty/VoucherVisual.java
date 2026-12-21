package com.coffeeshop.client.loyalty;

import com.coffeeshop.client.R;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Ánh xạ loại voucher sang 4 sắc nâu và định dạng tiền/ngày chuẩn Asia/Ho_Chi_Minh. */
public final class VoucherVisual {
    public enum Kind {
        FREESHIP,
        PERCENT,
        BOGO,
        FIXED,
        UNKNOWN
    }

    public enum Shade {
        CARAMEL(R.drawable.bg_voucher_caramel, R.color.mm_voucher_caramel_text),
        QUE(R.drawable.bg_voucher_que, R.color.mm_voucher_que_text),
        MAT_ONG(R.drawable.bg_voucher_matong, R.color.mm_voucher_matong_text),
        MOCHA(R.drawable.bg_voucher_mocha, R.color.mm_voucher_mocha_text);

        public final int bgDrawableRes;
        public final int textColorRes;

        Shade(int bgDrawableRes, int textColorRes) {
            this.bgDrawableRes = bgDrawableRes;
            this.textColorRes = textColorRes;
        }
    }

    private static final TimeZone VN_TZ = TimeZone.getTimeZone("Asia/Ho_Chi_Minh");

    private VoucherVisual() { }

    public static Shade shadeFor(Kind kind, int fallbackIndex) {
        if (kind == Kind.FREESHIP) return Shade.CARAMEL;
        if (kind == Kind.PERCENT) return Shade.QUE;
        if (kind == Kind.BOGO) return Shade.MAT_ONG;
        if (kind == Kind.FIXED) return Shade.MOCHA;
        Shade[] values = Shade.values();
        int idx = Math.floorMod(fallbackIndex, values.length);
        return values[idx];
    }

    public static String formatMoney(int amount) {
        NumberFormat nf = NumberFormat.getIntegerInstance(new Locale("vi", "VN"));
        return nf.format(amount).replace(',', '.') + "đ";
    }

    public static String formatDate(long epochMillis) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.US);
        sdf.setTimeZone(VN_TZ);
        return sdf.format(new Date(epochMillis));
    }
}
