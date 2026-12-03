package com.coffeeshop.client.ui.common;

import android.content.Context;

import com.coffeeshop.client.R;

import java.text.NumberFormat;
import java.util.Locale;

/** Định dạng giá tiền Việt Nam dùng thống nhất trong ứng dụng. */
public final class MoneyFormat {
    private MoneyFormat() { }

    /** Trả số tiền theo dạng 35.000đ. */
    public static String format(Context context, int amount) {
        String number = NumberFormat.getIntegerInstance(new Locale("vi", "VN")).format(amount);
        return context.getString(R.string.money_format, number);
    }
}
