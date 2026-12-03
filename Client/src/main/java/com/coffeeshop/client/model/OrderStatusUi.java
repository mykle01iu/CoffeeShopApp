package com.coffeeshop.client.model;

import android.content.Context;
import android.graphics.Color;
import com.coffeeshop.client.R;

public final class OrderStatusUi {
    private OrderStatusUi() { }
    public static int labelRes(OrderStatus status) {
        if (status == OrderStatus.PENDING) return R.string.order_status_pending;
        if (status == OrderStatus.PREPARING) return R.string.order_status_preparing;
        if (status == OrderStatus.COMPLETED) return R.string.order_status_completed;
        return R.string.order_status_cancelled;
    }
    public static int background(OrderStatus status) {
        if (status == OrderStatus.PENDING) return Color.parseColor("#E3F2FD");
        if (status == OrderStatus.PREPARING) return Color.parseColor("#FFF3E0");
        if (status == OrderStatus.COMPLETED) return Color.parseColor("#E8F5E9");
        return Color.parseColor("#F5F5F5");
    }
    public static int foreground(OrderStatus status) {
        if (status == OrderStatus.PENDING) return Color.parseColor("#1565C0");
        if (status == OrderStatus.PREPARING) return Color.parseColor("#EF6C00");
        if (status == OrderStatus.COMPLETED) return Color.parseColor("#2E7D32");
        return Color.parseColor("#757575");
    }
}
