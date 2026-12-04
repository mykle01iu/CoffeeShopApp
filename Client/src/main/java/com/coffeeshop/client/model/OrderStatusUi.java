package com.coffeeshop.client.model;

import android.content.Context;
import com.coffeeshop.client.R;

public final class OrderStatusUi {
    private OrderStatusUi() { }
    public static int labelRes(OrderStatus status) {
        if (status == OrderStatus.PENDING) return R.string.order_status_pending;
        if (status == OrderStatus.PREPARING) return R.string.order_status_preparing;
        if (status == OrderStatus.COMPLETED) return R.string.order_status_completed;
        return R.string.order_status_cancelled;
    }
    public static int background(Context context, OrderStatus status) {
        if (status == OrderStatus.PENDING) return context.getColor(R.color.status_pending_bg);
        if (status == OrderStatus.PREPARING) return context.getColor(R.color.status_preparing_bg);
        if (status == OrderStatus.COMPLETED) return context.getColor(R.color.status_completed_bg);
        return context.getColor(R.color.status_cancelled_bg);
    }
    public static int foreground(Context context, OrderStatus status) {
        if (status == OrderStatus.PENDING) return context.getColor(R.color.status_pending_fg);
        if (status == OrderStatus.PREPARING) return context.getColor(R.color.status_preparing_fg);
        if (status == OrderStatus.COMPLETED) return context.getColor(R.color.status_completed_fg);
        return context.getColor(R.color.status_cancelled_fg);
    }
}
