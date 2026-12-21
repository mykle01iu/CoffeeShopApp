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
        if (status == OrderStatus.PENDING) return context.getColor(R.color.mm_st_wait_bg);
        if (status == OrderStatus.PREPARING) return context.getColor(R.color.mm_st_doing_bg);
        if (status == OrderStatus.COMPLETED) return context.getColor(R.color.mm_st_done_bg);
        return context.getColor(R.color.mm_st_cancel_bg);
    }
    public static int foreground(Context context, OrderStatus status) {
        if (status == OrderStatus.PENDING) return context.getColor(R.color.mm_st_wait);
        if (status == OrderStatus.PREPARING) return context.getColor(R.color.mm_st_doing);
        if (status == OrderStatus.COMPLETED) return context.getColor(R.color.mm_st_done);
        return context.getColor(R.color.mm_st_cancel);
    }
}
