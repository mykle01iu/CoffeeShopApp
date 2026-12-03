package com.coffeeshop.client.ui.common;

import java.text.NumberFormat;
import java.util.Locale;

/** Định dạng giá tiền Việt Nam dùng thống nhất trong ứng dụng. */
public final class MoneyFormat {
    private MoneyFormat() { }

    /** Trả số tiền theo dạng 35.000đ. */
    public static String format(int amount) {
        return NumberFormat.getIntegerInstance(new Locale("vi", "VN")).format(amount) + "đ";
    }
}
