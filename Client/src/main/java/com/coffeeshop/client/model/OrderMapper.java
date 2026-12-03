package com.coffeeshop.client.model;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Các phép chuyển đổi đơn thuần cho dữ liệu đơn hàng từ backend. */
public final class OrderMapper {
    private static final String INPUT_DATE_FORMAT = "yyyy-MM-dd'T'HH:mm:ss";

    private OrderMapper() { }

    /** Chuyển id backend thành mã đơn hiển thị, tối thiểu sáu chữ số. */
    public static String formatOrderId(long id) {
        return "#" + String.format(Locale.ROOT, "%06d", id);
    }

    /** Chuyển trạng thái backend thành trạng thái được hỗ trợ trong app. */
    public static OrderStatus mapStatus(String status) {
        if (status == null) return OrderStatus.PREPARING;
        switch (status.trim().toUpperCase(Locale.ROOT)) {
            case "COMPLETED": return OrderStatus.COMPLETED;
            case "CANCELLED": return OrderStatus.CANCELLED;
            case "PENDING":
            case "PREPARING":
            default: return OrderStatus.PREPARING;
        }
    }

    /** Định dạng ngày ISO backend; nếu không phân tích được thì giữ nguyên chuỗi gốc. */
    public static String formatCreatedAt(String createdAt) {
        if (createdAt == null || createdAt.isEmpty()) return createdAt;
        Date parsedDate = parseCreatedAt(createdAt);
        if (parsedDate == null) return createdAt;
        SimpleDateFormat output = new SimpleDateFormat("HH:mm dd/MM/yyyy", Locale.getDefault());
        return output.format(parsedDate);
    }

    private static Date parseCreatedAt(String value) {
        String secondsOnly = value.length() > 19 ? value.substring(0, 19) : value;
        SimpleDateFormat parser = new SimpleDateFormat(INPUT_DATE_FORMAT, Locale.ROOT);
        parser.setLenient(false);
        ParsePosition position = new ParsePosition(0);
        Date result = parser.parse(secondsOnly, position);
        return result != null && position.getIndex() == secondsOnly.length() ? result : null;
    }
}
