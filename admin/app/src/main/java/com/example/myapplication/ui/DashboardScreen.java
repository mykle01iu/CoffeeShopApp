package com.example.myapplication.ui;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.myapplication.R;
import com.example.myapplication.auth.AccountStore;
import com.example.myapplication.data.BackendApi;
import com.example.myapplication.data.BackendApi.AdminStatistics;
import com.example.myapplication.data.BackendApi.TopSellingProduct;
import com.example.myapplication.model.Order;
import com.example.myapplication.model.Product;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DashboardScreen {

    private final Activity activity;
    private final Navigator navigator;
    private final AccountStore accounts;
    private final BackendApi backendApi;

    private TextView revenueTodayValue;
    private TextView revenueCompareValue;
    private TextView todayCompletedValue;
    private TextView urgentPendingValue;
    private TextView weeklyTotalValue;
    private TextView weeklyRangeValue;
    private RevenueChartView weeklyChart;
    private LinearLayout orderStatusList;
    private LinearLayout topDrinksList;
    private LinearLayout memberTiersList;

    private double computedTodayRevenue;
    private double computedWeekRevenue;
    private double computedMonthRevenue;
    private final float[] weekValues = new float[7];
    private final String[] weekDateKeys = new String[7];
    private final String[] weekDisplayDates = new String[7];

    public DashboardScreen(Activity activity, Navigator navigator,
                           AccountStore accounts, BackendApi backendApi) {
        this.activity = activity;
        this.navigator = navigator;
        this.accounts = accounts;
        this.backendApi = backendApi;
    }

    public void show() {
        activity.setContentView(R.layout.dashboard);
        LinearLayout content = activity.findViewById(R.id.dashboard_content);
        if (content == null) return;

        TextView date = activity.findViewById(R.id.dashboard_date);
        date.setText(new SimpleDateFormat("EEEE, dd/MM/yyyy", new Locale("vi", "VN")).format(new Date()));
        TextView greeting = activity.findViewById(R.id.dashboard_greeting);
        greeting.setText(greetingForCurrentTime());

        // Keep header + greeting + date (first 3 children) and rebuild the wireframe body cleanly.
        while (content.getChildCount() > 3) {
            content.removeViewAt(3);
        }

        buildTopSummaryCard(content);
        buildWeeklyRevenueCard(content);
        orderStatusList = addSectionCard(content, "SL đơn theo trạng thái");
        topDrinksList = addSectionCard(content, "Top đồ uống bán chạy");
        memberTiersList = addSectionCard(content, "Thành viên theo hạng");

        setSectionMessage(orderStatusList, "Đang tải thống kê đơn hàng...");
        setSectionMessage(topDrinksList, "Đang tải top đồ uống...");
        setSectionMessage(memberTiersList, "Đang tải thống kê thành viên...");

        initCurrentWeekDates();
        loadStatistics();
        loadOrders();
        loadTopSellingDrinks();
    }

    private void buildTopSummaryCard(LinearLayout content) {
        LinearLayout row = OrderUi.row(activity);
        LinearLayout.LayoutParams rowParams = OrderUi.params(-1, -2);
        rowParams.topMargin = UiUtils.dp(activity, 16);
        content.addView(row, rowParams);

        // Box 1: Doanh thu hôm nay
        LinearLayout left = OrderUi.card(activity);
        left.setClickable(true);
        left.setFocusable(true);
        left.setOnClickListener(v -> navigator.showRevenue());

        TextView leftTitle = OrderUi.text(activity, "Doanh thu hôm nay", 15, OrderUi.INK, true);
        left.addView(leftTitle);

        revenueTodayValue = OrderUi.text(activity, "…", 21, OrderUi.COFFEE, true);
        LinearLayout.LayoutParams rtvParams = OrderUi.params(-1, -2);
        rtvParams.topMargin = UiUtils.dp(activity, 10);
        left.addView(revenueTodayValue, rtvParams);

        revenueCompareValue = OrderUi.text(activity, "So với hôm qua: …", 11, OrderUi.MUTED, false);
        LinearLayout.LayoutParams rcvParams = OrderUi.params(-1, -2);
        rcvParams.topMargin = UiUtils.dp(activity, 6);
        left.addView(revenueCompareValue, rcvParams);

        LinearLayout.LayoutParams leftParams = new LinearLayout.LayoutParams(0, -1, 1f);
        leftParams.rightMargin = UiUtils.dp(activity, 5);
        row.addView(left, leftParams);

        // Box 2: Đơn hàng
        LinearLayout right = OrderUi.card(activity);
        right.setClickable(true);
        right.setFocusable(true);
        right.setOnClickListener(v -> navigator.showOrders("Cần xử lý"));

        TextView rightTitle = OrderUi.text(activity, "Đơn hàng", 15, OrderUi.INK, true);
        right.addView(rightTitle);

        LinearLayout countRow = OrderUi.row(activity);
        LinearLayout.LayoutParams crParams = OrderUi.params(-1, -2);
        crParams.topMargin = UiUtils.dp(activity, 10);
        todayCompletedValue = OrderUi.text(activity, "…", 22, OrderUi.INK, true);
        countRow.addView(todayCompletedValue);
        TextView todayHint = OrderUi.text(activity, " (Hôm nay)", 11, OrderUi.MUTED, false);
        countRow.addView(todayHint);
        right.addView(countRow, crParams);

        urgentPendingValue = OrderUi.text(activity, "Cần xử lý: …", 11, Color.rgb(174, 48, 36), true);
        LinearLayout.LayoutParams upParams = OrderUi.params(-1, -2);
        upParams.topMargin = UiUtils.dp(activity, 6);
        right.addView(urgentPendingValue, upParams);

        LinearLayout.LayoutParams rightParams = new LinearLayout.LayoutParams(0, -1, 1f);
        rightParams.leftMargin = UiUtils.dp(activity, 5);
        row.addView(right, rightParams);
    }

    private void buildWeeklyRevenueCard(LinearLayout content) {
        LinearLayout card = OrderUi.card(activity);
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(v -> showWeeklyRevenueDialog());
        LinearLayout.LayoutParams cardParams = OrderUi.params(-1, -2);
        cardParams.topMargin = UiUtils.dp(activity, 16);
        content.addView(card, cardParams);

        LinearLayout header = OrderUi.row(activity);
        TextView title = OrderUi.text(activity, "Doanh thu tuần", 16, OrderUi.INK, true);
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        weeklyTotalValue = OrderUi.text(activity, "…", 16, OrderUi.COFFEE, true);
        header.addView(weeklyTotalValue);
        card.addView(header);

        weeklyRangeValue = OrderUi.text(activity, "", 12, OrderUi.MUTED, false);
        LinearLayout.LayoutParams wrp = OrderUi.params(-1, -2);
        wrp.topMargin = UiUtils.dp(activity, 4);
        card.addView(weeklyRangeValue, wrp);

        weeklyChart = new RevenueChartView(activity);
        weeklyChart.setClickable(true);
        weeklyChart.setOnClickListener(v -> showWeeklyRevenueDialog());
        LinearLayout.LayoutParams chartParams = OrderUi.params(-1, UiUtils.dp(activity, 185));
        chartParams.topMargin = UiUtils.dp(activity, 12);
        card.addView(weeklyChart, chartParams);
    }

    private LinearLayout addSectionCard(LinearLayout content, String title) {
        LinearLayout card = OrderUi.card(activity);
        LinearLayout.LayoutParams cardParams = OrderUi.params(-1, -2);
        cardParams.topMargin = UiUtils.dp(activity, 16);
        content.addView(card, cardParams);

        TextView heading = OrderUi.text(activity, title, 16, OrderUi.INK, true);
        card.addView(heading);

        LinearLayout body = OrderUi.column(activity);
        LinearLayout.LayoutParams bodyParams = OrderUi.params(-1, -2);
        bodyParams.topMargin = UiUtils.dp(activity, 12);
        card.addView(body, bodyParams);
        return body;
    }

    private TextView iconBadge(String glyph, int fg, int bg) {
        TextView badge = OrderUi.text(activity, glyph, 13, fg, true);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(OrderUi.shape(bg, UiUtils.dp(activity, 8)));
        return badge;
    }

    private void initCurrentWeekDates() {
        Calendar cal = Calendar.getInstance(new Locale("vi", "VN"));
        cal.setFirstDayOfWeek(Calendar.MONDAY);
        int dayOfWeek = cal.get(Calendar.DAY_OF_WEEK);
        int offsetToMonday = dayOfWeek == Calendar.SUNDAY ? -6 : (Calendar.MONDAY - dayOfWeek);
        cal.add(Calendar.DAY_OF_MONTH, offsetToMonday);

        SimpleDateFormat keyFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        SimpleDateFormat displayFormat = new SimpleDateFormat("dd/MM", new Locale("vi", "VN"));
        for (int i = 0; i < 7; i++) {
            weekDateKeys[i] = keyFormat.format(cal.getTime());
            weekDisplayDates[i] = displayFormat.format(cal.getTime());
            cal.add(Calendar.DAY_OF_MONTH, 1);
        }
        if (weeklyRangeValue != null) {
            weeklyRangeValue.setText("Thứ 2 (" + weekDisplayDates[0] + ") – Chủ nhật (" + weekDisplayDates[6] + ")");
        }
    }

    private int currentWeekdayIndex() {
        int dayOfWeek = Calendar.getInstance().get(Calendar.DAY_OF_WEEK);
        return dayOfWeek == Calendar.SUNDAY ? 6 : (dayOfWeek - Calendar.MONDAY);
    }

    private void loadStatistics() {
        backendApi.getAdminStatistics(new BackendApi.Callback<AdminStatistics>() {
            @Override public void onSuccess(AdminStatistics stats) {
                if (activity.findViewById(R.id.dashboard_screen) == null) return;

                Map<String, Double> revenueByDate = new HashMap<>();
                String todayKey = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
                String monthPrefix = new SimpleDateFormat("yyyy-MM", Locale.US).format(new Date());
                double monthFromDaily = 0;
                if (stats.dailyStatistics != null) {
                    for (BackendApi.DailyStatistics row : stats.dailyStatistics) {
                        revenueByDate.put(row.date, row.revenue);
                        if (row.date != null && row.date.startsWith(monthPrefix)) {
                            monthFromDaily += row.revenue;
                        }
                    }
                }

                Calendar yesterdayCal = Calendar.getInstance();
                yesterdayCal.add(Calendar.DAY_OF_MONTH, -1);
                String yesterdayKey = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(yesterdayCal.getTime());

                double todayRev = revenueByDate.containsKey(todayKey)
                        ? revenueByDate.get(todayKey) : stats.revenueToday;
                double yesterdayRev = revenueByDate.containsKey(yesterdayKey)
                        ? revenueByDate.get(yesterdayKey) : stats.revenueYesterday;

                double weekSum = 0;
                for (int i = 0; i < 7; i++) {
                    double dayRev = revenueByDate.getOrDefault(weekDateKeys[i], 0d);
                    weekValues[i] = (float) dayRev;
                    weekSum += dayRev;
                }

                computedTodayRevenue = todayRev;
                computedWeekRevenue = Math.max(weekSum, stats.revenueWeek);
                computedMonthRevenue = Math.max(monthFromDaily, stats.revenueMonth);

                revenueTodayValue.setText(money(todayRev));
                updateYesterdayComparison(todayRev, yesterdayRev);
                weeklyTotalValue.setText(money(weekSum));
                weeklyChart.setWeeklyValues(weekValues, currentWeekdayIndex());

                long urgentCount = stats.pendingOrders + stats.preparingOrders;
                urgentPendingValue.setText("Cần xử lý: " + urgentCount + " đơn");

                populateOrderStatusBreakdown(stats);
                populateMemberTiers(stats);
            }

            @Override public void onError(BackendApi.ApiError error) {
                if (activity.findViewById(R.id.dashboard_screen) == null) return;
                revenueTodayValue.setText("—");
                revenueCompareValue.setText("Không tải được thống kê");
                weeklyTotalValue.setText("—");
                weeklyChart.setWeeklyValues(null, currentWeekdayIndex());
                setSectionMessage(orderStatusList, "Không tải được thống kê đơn hàng.");
                setSectionMessage(memberTiersList, "Không tải được thống kê thành viên.");
            }
        });
    }

    private void updateYesterdayComparison(double todayRev, double yesterdayRev) {
        if (yesterdayRev <= 0) {
            String pct = todayRev > 0 ? "+100%" : "+0%";
            revenueCompareValue.setText("So với hôm qua: " + pct);
            revenueCompareValue.setTextColor(Color.rgb(39, 112, 65));
            return;
        }
        long diffPct = Math.round(((todayRev - yesterdayRev) / yesterdayRev) * 100.0);
        String sign = diffPct >= 0 ? "+" : "";
        revenueCompareValue.setText("So với hôm qua: " + sign + diffPct + "%");
        revenueCompareValue.setTextColor(diffPct >= 0
                ? Color.rgb(39, 112, 65) : Color.rgb(160, 54, 48));
    }

    private void loadOrders() {
        backendApi.getAdminOrders(new BackendApi.Callback<List<Order>>() {
            @Override public void onSuccess(List<Order> result) {
                if (activity.findViewById(R.id.dashboard_screen) == null) return;
                String todayPrefix = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
                int todayCompleted = 0;
                int urgent = 0;
                double todayOrdersRev = 0;
                double weekOrdersRev = 0;
                double monthOrdersRev = 0;
                float[] weekFromOrders = new float[7];
                String monthPrefix = new SimpleDateFormat("yyyy-MM", Locale.US).format(new Date());
                if (result != null) {
                    for (Order order : result) {
                        if ("Chờ xác nhận".equals(order.status) || "Đang chuẩn bị".equals(order.status)) {
                            urgent++;
                        }
                        if (order.dateTime != null && order.dateTime.startsWith(todayPrefix)
                                && "Hoàn thành".equals(order.status)) {
                            todayCompleted++;
                        }
                        if (order.dateTime != null && !"Đã hủy".equals(order.status)) {
                            String orderDay = order.dateTime.length() >= 10
                                    ? order.dateTime.substring(0, 10) : order.dateTime;
                            double total = order.getTotal();
                            if (orderDay.equals(todayPrefix)) {
                                todayOrdersRev += total;
                            }
                            if (orderDay.startsWith(monthPrefix)) {
                                monthOrdersRev += total;
                            }
                            for (int i = 0; i < 7; i++) {
                                if (orderDay.equals(weekDateKeys[i])) {
                                    weekFromOrders[i] += (float) total;
                                    weekOrdersRev += total;
                                    break;
                                }
                            }
                        }
                    }
                }
                todayCompletedValue.setText(String.valueOf(todayCompleted));
                if (urgentPendingValue.getText().toString().contains("…")) {
                    urgentPendingValue.setText("Cần xử lý: " + urgent + " đơn");
                }
                if (todayOrdersRev > computedTodayRevenue) {
                    computedTodayRevenue = todayOrdersRev;
                    revenueTodayValue.setText(money(computedTodayRevenue));
                }
                if (weekOrdersRev > computedWeekRevenue) {
                    computedWeekRevenue = weekOrdersRev;
                    for (int i = 0; i < 7; i++) {
                        weekValues[i] = Math.max(weekValues[i], weekFromOrders[i]);
                    }
                    weeklyTotalValue.setText(money(computedWeekRevenue));
                    weeklyChart.setWeeklyValues(weekValues, currentWeekdayIndex());
                }
                if (monthOrdersRev > computedMonthRevenue) {
                    computedMonthRevenue = monthOrdersRev;
                }
            }

            @Override public void onError(BackendApi.ApiError error) {
                if (activity.findViewById(R.id.dashboard_screen) == null) return;
                todayCompletedValue.setText("—");
                if (urgentPendingValue.getText().toString().contains("…")) {
                    urgentPendingValue.setText("Cần xử lý: —");
                }
            }
        });
    }

    private void populateOrderStatusBreakdown(AdminStatistics stats) {
        if (orderStatusList == null) return;
        orderStatusList.removeAllViews();
        long max = Math.max(1L, Math.max(
                Math.max(stats.completedOrders, stats.preparingOrders),
                Math.max(stats.pendingOrders, stats.cancelledOrders)));

        addStatusBarRow(orderStatusList, "Hoàn thành", stats.completedOrders, max,
                Color.rgb(39, 112, 65), Color.rgb(220, 244, 228), "Hoàn thành", false);
        addStatusBarRow(orderStatusList, "Đang pha chế", stats.preparingOrders, max,
                Color.rgb(40, 104, 170), Color.rgb(224, 238, 252), "Đang chuẩn bị", true);
        addStatusBarRow(orderStatusList, "Chờ xác nhận", stats.pendingOrders, max,
                Color.rgb(217, 119, 6), Color.rgb(255, 243, 205), "Chờ xác nhận", true);
        addStatusBarRow(orderStatusList, "Đã hủy", stats.cancelledOrders, max,
                Color.rgb(160, 54, 48), Color.rgb(252, 226, 224), "Đã hủy", true);
    }

    private void addStatusBarRow(LinearLayout parent, String label, long count, long max,
                                 int barColor, int badgeBg, String filterStatus, boolean topGap) {
        LinearLayout row = OrderUi.row(activity);
        if (topGap) {
            LinearLayout.LayoutParams rp = OrderUi.params(-1, -2);
            rp.topMargin = UiUtils.dp(activity, 10);
            row.setLayoutParams(rp);
        }
        row.setOnClickListener(v -> navigator.showOrders(filterStatus));

        TextView labelView = OrderUi.text(activity, label, 13, OrderUi.INK, true);
        row.addView(labelView, new LinearLayout.LayoutParams(UiUtils.dp(activity, 102), -2));

        LinearLayout track = new LinearLayout(activity);
        track.setBackground(OrderUi.shape(Color.rgb(243, 237, 231), UiUtils.dp(activity, 6)));
        LinearLayout.LayoutParams trackParams = new LinearLayout.LayoutParams(0, UiUtils.dp(activity, 10), 1f);
        trackParams.leftMargin = UiUtils.dp(activity, 6);
        trackParams.rightMargin = UiUtils.dp(activity, 10);

        float ratio = Math.max(0f, Math.min(1f, (float) count / (float) max));
        if (count > 0) {
            View fill = new View(activity);
            fill.setBackground(OrderUi.shape(barColor, UiUtils.dp(activity, 6)));
            track.addView(fill, new LinearLayout.LayoutParams(0, -1, ratio));
        }
        if (ratio < 1f) {
            View rest = new View(activity);
            track.addView(rest, new LinearLayout.LayoutParams(0, -1, 1f - ratio));
        }
        row.addView(track, trackParams);

        TextView countBadge = OrderUi.text(activity, String.valueOf(count), 12, barColor, true);
        countBadge.setGravity(Gravity.CENTER);
        countBadge.setMinWidth(UiUtils.dp(activity, 36));
        countBadge.setPadding(UiUtils.dp(activity, 8), UiUtils.dp(activity, 4),
                UiUtils.dp(activity, 8), UiUtils.dp(activity, 4));
        countBadge.setBackground(OrderUi.shape(badgeBg, UiUtils.dp(activity, 10)));
        row.addView(countBadge);

        parent.addView(row);
    }

    private void loadTopSellingDrinks() {
        backendApi.getTopSellingProducts(new BackendApi.Callback<List<TopSellingProduct>>() {
            @Override public void onSuccess(List<TopSellingProduct> topList) {
                if (activity.findViewById(R.id.dashboard_screen) == null) return;
                backendApi.getProducts(new BackendApi.Callback<List<Product>>() {
                    @Override public void onSuccess(List<Product> products) {
                        if (activity.findViewById(R.id.dashboard_screen) == null) return;
                        Map<Integer, String> names = new HashMap<>();
                        if (products != null) {
                            for (Product p : products) names.put(p.id, p.name);
                        }
                        populateTopDrinks(topList, names);
                    }

                    @Override public void onError(BackendApi.ApiError error) {
                        if (activity.findViewById(R.id.dashboard_screen) == null) return;
                        populateTopDrinks(topList, new HashMap<>());
                    }
                });
            }

            @Override public void onError(BackendApi.ApiError error) {
                if (activity.findViewById(R.id.dashboard_screen) == null) return;
                setSectionMessage(topDrinksList, "Không tải được top đồ uống bán chạy.");
            }
        });
    }

    private void populateTopDrinks(List<TopSellingProduct> topList, Map<Integer, String> names) {
        if (topDrinksList == null) return;
        topDrinksList.removeAllViews();

        LinearLayout header = OrderUi.row(activity);
        header.addView(OrderUi.text(activity, "#", 12, OrderUi.MUTED, true),
                new LinearLayout.LayoutParams(UiUtils.dp(activity, 28), -2));
        header.addView(OrderUi.text(activity, "Tên SP", 12, OrderUi.MUTED, true),
                new LinearLayout.LayoutParams(0, -2, 1f));
        header.addView(OrderUi.text(activity, "Số lượng bán", 12, OrderUi.MUTED, true));
        topDrinksList.addView(header);

        int count = topList == null ? 0 : Math.min(5, topList.size());
        if (count == 0) {
            TextView empty = OrderUi.text(activity, "Chưa có dữ liệu bán chạy trong 30 ngày qua.",
                    13, OrderUi.MUTED, false);
            LinearLayout.LayoutParams ep = OrderUi.params(-1, -2);
            ep.topMargin = UiUtils.dp(activity, 10);
            topDrinksList.addView(empty, ep);
            return;
        }

        for (int i = 0; i < count; i++) {
            TopSellingProduct item = topList.get(i);
            View divider = new View(activity);
            divider.setBackgroundColor(Color.rgb(238, 232, 225));
            LinearLayout.LayoutParams dp = OrderUi.params(-1, UiUtils.dp(activity, 1));
            dp.topMargin = UiUtils.dp(activity, 8);
            dp.bottomMargin = UiUtils.dp(activity, 8);
            topDrinksList.addView(divider, dp);

            LinearLayout row = OrderUi.row(activity);
            row.addView(OrderUi.text(activity, String.valueOf(i + 1), 13, OrderUi.COFFEE, true),
                    new LinearLayout.LayoutParams(UiUtils.dp(activity, 28), -2));

            String productName = names.get(item.productId);
            if (productName == null || productName.trim().isEmpty()) {
                productName = "Sản phẩm #" + item.productId;
            }
            TextView nameView = OrderUi.text(activity, productName, 14, OrderUi.INK, true);
            nameView.setMaxLines(1);
            nameView.setEllipsize(android.text.TextUtils.TruncateAt.END);
            row.addView(nameView, new LinearLayout.LayoutParams(0, -2, 1f));

            TextView qtyBadge = OrderUi.text(activity, String.valueOf(item.quantity), 12,
                    OrderUi.COFFEE, true);
            qtyBadge.setGravity(Gravity.CENTER);
            qtyBadge.setMinWidth(UiUtils.dp(activity, 36));
            qtyBadge.setPadding(UiUtils.dp(activity, 8), UiUtils.dp(activity, 4),
                    UiUtils.dp(activity, 8), UiUtils.dp(activity, 4));
            qtyBadge.setBackground(OrderUi.shape(Color.rgb(247, 232, 216), UiUtils.dp(activity, 10)));
            row.addView(qtyBadge);
            topDrinksList.addView(row);
        }
    }

    private void populateMemberTiers(AdminStatistics stats) {
        if (memberTiersList == null) return;
        memberTiersList.removeAllViews();
        String[][] tiers = {
                {"SEED", "Hạt mầm"},
                {"SPROUT", "Chồi non"},
                {"GREEN_LEAF", "Lá xanh"},
                {"FLOWER", "Hoa mộc"}
        };
        for (int i = 0; i < tiers.length; i++) {
            if (i > 0) {
                View divider = new View(activity);
                divider.setBackgroundColor(Color.rgb(238, 232, 225));
                LinearLayout.LayoutParams dp = OrderUi.params(-1, UiUtils.dp(activity, 1));
                dp.topMargin = UiUtils.dp(activity, 8);
                dp.bottomMargin = UiUtils.dp(activity, 8);
                memberTiersList.addView(divider, dp);
            }
            String code = tiers[i][0];
            String label = tiers[i][1];
            long count = stats.membersByTier != null && stats.membersByTier.containsKey(code)
                    ? stats.membersByTier.get(code)
                    : 0L;
            LinearLayout row = OrderUi.row(activity);
            row.addView(OrderUi.text(activity, label, 14, OrderUi.INK, true),
                    new LinearLayout.LayoutParams(0, -2, 1f));
            TextView badge = OrderUi.text(activity, count + " thành viên", 12, OrderUi.COFFEE, true);
            badge.setPadding(UiUtils.dp(activity, 10), UiUtils.dp(activity, 5),
                    UiUtils.dp(activity, 10), UiUtils.dp(activity, 5));
            badge.setBackground(OrderUi.shape(Color.rgb(247, 232, 216), UiUtils.dp(activity, 12)));
            row.addView(badge);
            memberTiersList.addView(row);
        }
    }

    private void showWeeklyRevenueDialog() {
        ScrollView scroll = new ScrollView(activity);
        LinearLayout root = OrderUi.column(activity);
        root.setPadding(UiUtils.dp(activity, 20), UiUtils.dp(activity, 20),
                UiUtils.dp(activity, 20), UiUtils.dp(activity, 18));
        scroll.addView(root);

        TextView badge = OrderUi.text(activity, "THỐNG KÊ DOANH THU", 11, OrderUi.COFFEE, true);
        badge.setPadding(UiUtils.dp(activity, 10), UiUtils.dp(activity, 5),
                UiUtils.dp(activity, 10), UiUtils.dp(activity, 5));
        badge.setBackground(OrderUi.shape(Color.rgb(247, 232, 216), UiUtils.dp(activity, 12)));
        root.addView(badge, OrderUi.params(-2, -2));

        TextView title = OrderUi.text(activity, "Doanh thu theo ngày, tuần, tháng", 18, OrderUi.INK, true);
        LinearLayout.LayoutParams tp = OrderUi.params(-1, -2);
        tp.topMargin = UiUtils.dp(activity, 10);
        root.addView(title, tp);

        double todayRev = computedTodayRevenue;
        double weekRev = computedWeekRevenue;
        double monthRev = computedMonthRevenue;

        LinearLayout summaryRow = OrderUi.row(activity);
        LinearLayout.LayoutParams srp = OrderUi.params(-1, -2);
        srp.topMargin = UiUtils.dp(activity, 12);
        root.addView(summaryRow, srp);
        summaryRow.addView(summaryPill("Hôm nay", money(todayRev)),
                new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(0, -2, 1f);
        wp.leftMargin = UiUtils.dp(activity, 8);
        summaryRow.addView(summaryPill("Tuần này", money(weekRev)), wp);
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(0, -2, 1f);
        mp.leftMargin = UiUtils.dp(activity, 8);
        summaryRow.addView(summaryPill("Tháng này", money(monthRev)), mp);

        TextView weekHeading = OrderUi.text(activity, "Chi tiết từng thứ trong tuần", 14, OrderUi.INK, true);
        LinearLayout.LayoutParams whp = OrderUi.params(-1, -2);
        whp.topMargin = UiUtils.dp(activity, 16);
        root.addView(weekHeading, whp);

        String[] fullDayNames = {"Thứ 2", "Thứ 3", "Thứ 4", "Thứ 5", "Thứ 6", "Thứ 7", "Chủ nhật"};
        for (int i = 0; i < 7; i++) {
            LinearLayout row = OrderUi.row(activity);
            row.setPadding(UiUtils.dp(activity, 12), UiUtils.dp(activity, 10),
                    UiUtils.dp(activity, 12), UiUtils.dp(activity, 10));
            row.setBackground(OrderUi.shape(Color.rgb(250, 246, 242), UiUtils.dp(activity, 12)));
            LinearLayout.LayoutParams rp = OrderUi.params(-1, -2);
            rp.topMargin = UiUtils.dp(activity, 6);
            root.addView(row, rp);

            String label = fullDayNames[i] + " (" + weekDisplayDates[i] + ")";
            row.addView(OrderUi.text(activity, label, 13, OrderUi.INK, false),
                    new LinearLayout.LayoutParams(0, -2, 1f));
            row.addView(OrderUi.text(activity, money(weekValues[i]), 13, OrderUi.COFFEE, true));
        }

        AlertDialog dialog = new AlertDialog.Builder(activity).setView(scroll).create();

        LinearLayout actions = OrderUi.row(activity);
        LinearLayout.LayoutParams ap = OrderUi.params(-1, -2);
        ap.topMargin = UiUtils.dp(activity, 16);
        root.addView(actions, ap);

        TextView detailBtn = OrderUi.text(activity, "Xem theo ngày", 14, OrderUi.COFFEE, true);
        detailBtn.setGravity(Gravity.CENTER);
        detailBtn.setPadding(0, UiUtils.dp(activity, 12), 0, UiUtils.dp(activity, 12));
        detailBtn.setBackground(OrderUi.shape(Color.rgb(247, 232, 216), UiUtils.dp(activity, 14)));
        detailBtn.setOnClickListener(v -> {
            dialog.dismiss();
            navigator.showRevenue();
        });
        actions.addView(detailBtn, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView closeBtn = OrderUi.text(activity, "Đóng", 14, Color.WHITE, true);
        closeBtn.setGravity(Gravity.CENTER);
        closeBtn.setPadding(0, UiUtils.dp(activity, 12), 0, UiUtils.dp(activity, 12));
        closeBtn.setBackground(OrderUi.shape(OrderUi.COFFEE, UiUtils.dp(activity, 14)));
        closeBtn.setOnClickListener(v -> dialog.dismiss());
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1f);
        cp.leftMargin = UiUtils.dp(activity, 10);
        actions.addView(closeBtn, cp);

        dialog.setOnShowListener(ignored -> AdminDialogs.applyRoundedWindow(activity, dialog));
        dialog.show();
    }

    private LinearLayout summaryPill(String label, String value) {
        LinearLayout box = OrderUi.column(activity);
        box.setPadding(UiUtils.dp(activity, 10), UiUtils.dp(activity, 10),
                UiUtils.dp(activity, 10), UiUtils.dp(activity, 10));
        box.setBackground(OrderUi.shape(Color.rgb(250, 246, 242), UiUtils.dp(activity, 12)));
        box.addView(OrderUi.text(activity, label, 11, OrderUi.MUTED, false));
        TextView val = OrderUi.text(activity, value, 13, OrderUi.INK, true);
        LinearLayout.LayoutParams vp = OrderUi.params(-1, -2);
        vp.topMargin = UiUtils.dp(activity, 4);
        box.addView(val, vp);
        return box;
    }

    private void setSectionMessage(LinearLayout container, String message) {
        if (container == null) return;
        container.removeAllViews();
        container.addView(OrderUi.text(activity, message, 13, OrderUi.MUTED, false));
    }

    private String greetingForCurrentTime() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour >= 5 && hour < 11) return "Chào buổi sáng";
        if (hour >= 11 && hour < 13) return "Chào buổi trưa";
        if (hour >= 13 && hour < 18) return "Chào buổi chiều";
        return "Chào buổi tối";
    }

    private String money(double amount) {
        NumberFormat format = NumberFormat.getNumberInstance(new Locale("vi", "VN"));
        format.setMaximumFractionDigits(0);
        return format.format(Math.round(amount)) + " ₫";
    }
}
