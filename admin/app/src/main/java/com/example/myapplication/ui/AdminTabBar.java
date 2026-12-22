package com.example.myapplication.ui;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Adds the persistent four-section navigation to authenticated admin screens. */
public final class AdminTabBar {
    public static final int OVERVIEW = 0;
    public static final int ORDERS = 1;
    public static final int MENU = 2;
    public static final int MORE = 3;

    private static final String[] LABELS = {"Tổng quan", "Đơn hàng", "Menu", "Khác"};
    private static final String[] ICONS = {"", "▤", "", ""};
    private static final Object SHELL_TAG = new Object();

    private AdminTabBar() { }

    public static void install(Activity activity, Navigator navigator, int selected) {
        FrameLayout content = activity.findViewById(android.R.id.content);
        if (content == null || content.getChildCount() == 0) return;
        View page = content.getChildAt(0);
        if (page.getTag() == SHELL_TAG) return;
        content.removeView(page);

        LinearLayout shell = new LinearLayout(activity);
        shell.setTag(SHELL_TAG);
        shell.setOrientation(LinearLayout.VERTICAL);
        OrderUi.applyBackground(shell);
        content.addView(shell, new FrameLayout.LayoutParams(-1, -1));
        shell.addView(page, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout tabs = new LinearLayout(activity);
        tabs.setGravity(Gravity.CENTER_VERTICAL);
        tabs.setPadding(OrderUi.dp(activity, 8), OrderUi.dp(activity, 7),
                OrderUi.dp(activity, 8), OrderUi.dp(activity, 7));
        GradientDrawable barBackground = new GradientDrawable();
        barBackground.setColor(Color.WHITE);
        float topRadius = OrderUi.dp(activity, 12);
        barBackground.setCornerRadii(new float[]{topRadius, topRadius, topRadius, topRadius,
                0, 0, 0, 0});
        barBackground.setStroke(OrderUi.dp(activity, 1), Color.rgb(236, 226, 216));
        tabs.setBackground(barBackground);
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(-1,
                OrderUi.dp(activity, 68));
        shell.addView(tabs, barParams);

        for (int i = 0; i < LABELS.length; i++) {
            final int index = i;
            LinearLayout item = new LinearLayout(activity);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setPadding(0, OrderUi.dp(activity, 4), 0, OrderUi.dp(activity, 4));
            if (i == selected) {
                item.setBackground(OrderUi.shape(Color.rgb(248, 241, 234), OrderUi.dp(activity, 14)));
            }
            if (i == OVERVIEW || i == MENU || i == MORE) {
                ImageView icon = new ImageView(activity);
                int iconResource = i == OVERVIEW
                        ? com.example.myapplication.R.drawable.ic_tab_overview
                        : i == MENU ? com.example.myapplication.R.drawable.ic_tab_menu
                        : com.example.myapplication.R.drawable.ic_tab_more;
                icon.setImageResource(iconResource);
                icon.setColorFilter(i == selected ? OrderUi.COFFEE : OrderUi.MUTED);
                icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                item.addView(icon, new LinearLayout.LayoutParams(-1, OrderUi.dp(activity, 23)));
            } else {
                TextView icon = new TextView(activity);
                icon.setText(ICONS[i]);
                icon.setTextSize(20);
                icon.setGravity(Gravity.CENTER);
                icon.setTextColor(i == selected ? OrderUi.COFFEE : OrderUi.MUTED);
                item.addView(icon, new LinearLayout.LayoutParams(-1, OrderUi.dp(activity, 23)));
            }
            TextView label = new TextView(activity);
            label.setText(LABELS[i]);
            label.setTextSize(11);
            label.setTypeface(Typeface.DEFAULT, i == selected ? Typeface.BOLD : Typeface.NORMAL);
            label.setGravity(Gravity.CENTER);
            label.setTextColor(i == selected ? OrderUi.COFFEE : OrderUi.MUTED);
            item.addView(label, new LinearLayout.LayoutParams(-1, -2));
            item.setClickable(true);
            item.setFocusable(true);
            item.setOnClickListener(v -> {
                if (index == OVERVIEW) navigator.showDashboard();
                else if (index == ORDERS) navigator.showOrders();
                else if (index == MENU) navigator.showCategories();
                else navigator.showMore();
            });
            LinearLayout.LayoutParams itemParams = new LinearLayout.LayoutParams(0, -1, 1);
            itemParams.setMargins(OrderUi.dp(activity, 2), 0,
                    OrderUi.dp(activity, 2), 0);
            tabs.addView(item, itemParams);
        }
    }
}
