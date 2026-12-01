package com.example.myapplication.ui;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.example.myapplication.data.BackendApi;
import com.example.myapplication.data.BackendApi.DailyStatistics;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/** Daily revenue reporting backed by administrator statistics. */
public class RevenueScreen {
    private static final int BROWN = Color.rgb(112, 69, 47);

    private final Activity activity;
    private final Navigator navigator;
    private final BackendApi backendApi;
    private Calendar selectedDay = Calendar.getInstance(new Locale("vi", "VN"));
    private TextView amount;
    private TextView status;
    private int requestId;

    public RevenueScreen(Activity activity, Navigator navigator, BackendApi backendApi) {
        this.activity = activity;
        this.navigator = navigator;
        this.backendApi = backendApi;
    }

    public void show() { render(); }

    private void render() {
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(OrderUi.BG);
        LinearLayout root = OrderUi.column(activity);
        root.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 18),
                OrderUi.dp(activity, 20), OrderUi.dp(activity, 28));
        scroll.addView(root);

        LinearLayout header = OrderUi.row(activity);
        TextView back = OrderUi.text(activity, "‹", 32, OrderUi.INK, false);
        back.setGravity(Gravity.CENTER);
        back.setBackground(OrderUi.shape(Color.WHITE, OrderUi.dp(activity, 14)));
        header.addView(back, OrderUi.params(OrderUi.dp(activity, 44), OrderUi.dp(activity, 44)));
        back.setOnClickListener(v -> navigator.showDashboard());
        LinearLayout heading = OrderUi.column(activity);
        heading.addView(OrderUi.text(activity, "MỘC MIÊN  /  QUẢN TRỊ", 10, BROWN, true));
        heading.addView(OrderUi.text(activity, "Quản lý doanh thu", 21, OrderUi.INK, true));
        LinearLayout.LayoutParams headingParams = OrderUi.params(0, -2);
        headingParams.leftMargin = OrderUi.dp(activity, 12);
        headingParams.weight = 1;
        header.addView(heading, headingParams);
        root.addView(header);

        LinearLayout dateCard = OrderUi.card(activity);
        LinearLayout dateRow = OrderUi.row(activity);
        TextView previous = arrow("‹");
        dateRow.addView(previous, OrderUi.params(OrderUi.dp(activity, 40), OrderUi.dp(activity, 42)));
        previous.setOnClickListener(v -> shiftDay(-1));
        TextView date = OrderUi.text(activity, "", 14, OrderUi.INK, true);
        date.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dateParams = OrderUi.params(0, -2);
        dateParams.weight = 1;
        dateRow.addView(date, dateParams);
        TextView next = arrow("›");
        dateRow.addView(next, OrderUi.params(OrderUi.dp(activity, 40), OrderUi.dp(activity, 42)));
        next.setOnClickListener(v -> shiftDay(1));
        dateCard.addView(dateRow);
        LinearLayout.LayoutParams dateCardParams = OrderUi.params(-1, -2);
        dateCardParams.topMargin = OrderUi.dp(activity, 20);
        root.addView(dateCard, dateCardParams);

        LinearLayout revenueCard = OrderUi.column(activity);
        revenueCard.setPadding(OrderUi.dp(activity, 18), OrderUi.dp(activity, 18),
                OrderUi.dp(activity, 18), OrderUi.dp(activity, 18));
        GradientDrawable background = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{Color.rgb(112, 69, 47), Color.rgb(145, 97, 67)});
        background.setCornerRadius(OrderUi.dp(activity, 18));
        revenueCard.setBackground(background);
        LinearLayout.LayoutParams revenueParams = OrderUi.params(-1, -2);
        revenueParams.topMargin = OrderUi.dp(activity, 14);
        root.addView(revenueCard, revenueParams);
        revenueCard.addView(OrderUi.text(activity, "DOANH THU TRONG NGÀY", 11,
                Color.rgb(238, 224, 211), true));
        amount = OrderUi.text(activity, "…", 28, Color.WHITE, true);
        LinearLayout.LayoutParams amountParams = OrderUi.params(-2, -2);
        amountParams.topMargin = OrderUi.dp(activity, 7);
        revenueCard.addView(amount, amountParams);

        status = OrderUi.text(activity, "Đang tải số liệu từ backend…", 12, OrderUi.MUTED, false);
        LinearLayout.LayoutParams statusParams = OrderUi.params(-1, -2);
        statusParams.topMargin = OrderUi.dp(activity, 12);
        root.addView(status, statusParams);
        activity.setContentView(scroll);

        SimpleDateFormat keyFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        String selectedKey = keyFormat.format(selectedDay.getTime());
        int currentRequestId = ++requestId;
        date.setText(formatDate(selectedDay));
        backendApi.getAdminStatistics(new BackendApi.Callback<BackendApi.AdminStatistics>() {
            @Override public void onSuccess(BackendApi.AdminStatistics result) {
                if (currentRequestId != requestId) return;
                double dailyRevenue = 0;
                boolean found = false;
                List<DailyStatistics> rows = result == null ? null : result.dailyStatistics;
                if (rows != null) for (DailyStatistics row : rows) {
                    if (selectedKey.equals(row.date)) {
                        dailyRevenue += row.revenue;
                        found = true;
                    }
                }
                amount.setText(money(dailyRevenue));
                status.setText(found ? "Số liệu doanh thu từ backend" : "Chưa có dữ liệu doanh thu cho ngày này");
            }

            @Override public void onError(BackendApi.ApiError error) {
                if (currentRequestId != requestId) return;
                amount.setText("—");
                status.setText("Không tải được thống kê: " + error.message);
            }
        });
    }

    private TextView arrow(String glyph) {
        TextView view = OrderUi.text(activity, glyph, 26, BROWN, false);
        view.setGravity(Gravity.CENTER);
        view.setBackground(OrderUi.shape(Color.rgb(255, 248, 239), OrderUi.dp(activity, 12)));
        return view;
    }

    private void shiftDay(int days) {
        selectedDay.add(Calendar.DAY_OF_MONTH, days);
        Calendar today = Calendar.getInstance();
        if (selectedDay.after(today)) selectedDay = today;
        render();
    }

    private String formatDate(Calendar value) {
        return new SimpleDateFormat("EEEE, dd/MM/yyyy", new Locale("vi", "VN")).format(value.getTime());
    }

    private String money(double value) {
        return OrderUi.money((int) Math.round(value));
    }
}
