package com.example.myapplication.ui;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.myapplication.data.BackendApi;
import com.example.myapplication.model.Order;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Day, week, and month revenue reporting backed by administrator statistics. */
public class RevenueScreen {
    private static final int BROWN = Color.rgb(112, 69, 47);

    private enum PeriodMode { DAY, WEEK, MONTH }

    private final Activity activity;
    private final Navigator navigator;
    private final BackendApi backendApi;
    private Calendar selectedDay = Calendar.getInstance(new Locale("vi", "VN"));
    private PeriodMode mode = PeriodMode.DAY;
    private TextView amount;
    private TextView orderCount;
    private TextView status;
    private TextView listTitle;
    private TextView dateLabel;
    private TextView revenueHeadingView;
    private TextView dayTab;
    private TextView weekTab;
    private TextView monthTab;
    private LinearLayout root;
    private LinearLayout ordersList;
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
        OrderUi.applyBackground(scroll);
        root = OrderUi.column(activity);
        root.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 18),
                OrderUi.dp(activity, 20), OrderUi.dp(activity, 28));
        scroll.addView(root);

        LinearLayout header = OrderUi.row(activity);
        TextView back = OrderUi.text(activity, "‹", 32, OrderUi.INK, false);
        back.setGravity(Gravity.CENTER);
        back.setBackground(OrderUi.shape(Color.WHITE, OrderUi.dp(activity, 14)));
        header.addView(back, OrderUi.params(OrderUi.dp(activity, 44), OrderUi.dp(activity, 44)));
        UiMotion.attachPressFeedback(back, 0.92f);
        back.setOnClickListener(v -> {
            AdminTabBar.setNextTransition(activity, UiMotion.TransitionType.POP);
            navigator.showDashboard();
        });
        LinearLayout heading = OrderUi.column(activity);
        heading.addView(OrderUi.text(activity, "MỘC MIÊN  /  QUẢN TRỊ", 10, BROWN, true));
        heading.addView(OrderUi.text(activity, "Quản lý doanh thu", 21, OrderUi.INK, true));
        LinearLayout.LayoutParams headingParams = OrderUi.params(0, -2);
        headingParams.leftMargin = OrderUi.dp(activity, 12);
        headingParams.weight = 1;
        header.addView(heading, headingParams);
        root.addView(header);

        LinearLayout modeRow = OrderUi.row(activity);
        LinearLayout.LayoutParams modeRowParams = OrderUi.params(-1, -2);
        modeRowParams.topMargin = OrderUi.dp(activity, 16);
        root.addView(modeRow, modeRowParams);
        dayTab = modeTab("Theo ngày", PeriodMode.DAY);
        weekTab = modeTab("Theo tuần", PeriodMode.WEEK);
        monthTab = modeTab("Theo tháng", PeriodMode.MONTH);
        modeRow.addView(dayTab, new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout.LayoutParams weekTabParams = new LinearLayout.LayoutParams(0, -2, 1f);
        weekTabParams.leftMargin = OrderUi.dp(activity, 8);
        modeRow.addView(weekTab, weekTabParams);
        LinearLayout.LayoutParams monthTabParams = new LinearLayout.LayoutParams(0, -2, 1f);
        monthTabParams.leftMargin = OrderUi.dp(activity, 8);
        modeRow.addView(monthTab, monthTabParams);

        LinearLayout dateCard = OrderUi.card(activity);
        LinearLayout dateRow = OrderUi.row(activity);
        TextView previous = arrow("‹");
        dateRow.addView(previous, OrderUi.params(OrderUi.dp(activity, 40), OrderUi.dp(activity, 42)));
        UiMotion.attachPressFeedback(previous, 0.90f);
        previous.setOnClickListener(v -> shiftPeriod(-1));
        dateLabel = OrderUi.text(activity, formatPeriodLabel() + " ▾", 14, OrderUi.INK, true);
        dateLabel.setGravity(Gravity.CENTER);
        dateLabel.setClickable(true);
        dateLabel.setFocusable(true);
        dateLabel.setPadding(0, OrderUi.dp(activity, 8), 0, OrderUi.dp(activity, 8));
        UiMotion.attachPressFeedback(dateLabel, 0.96f);
        dateLabel.setOnClickListener(v -> openPeriodPicker());
        LinearLayout.LayoutParams dateParams = OrderUi.params(0, -2);
        dateParams.weight = 1;
        dateRow.addView(dateLabel, dateParams);
        TextView next = arrow("›");
        dateRow.addView(next, OrderUi.params(OrderUi.dp(activity, 40), OrderUi.dp(activity, 42)));
        UiMotion.attachPressFeedback(next, 0.90f);
        next.setOnClickListener(v -> shiftPeriod(1));
        dateCard.addView(dateRow);
        LinearLayout.LayoutParams dateCardParams = OrderUi.params(-1, -2);
        dateCardParams.topMargin = OrderUi.dp(activity, 12);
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
        revenueHeadingView = OrderUi.text(activity, revenueHeadingText(), 11,
                Color.rgb(238, 224, 211), true);
        revenueCard.addView(revenueHeadingView);
        amount = OrderUi.text(activity, "…", 28, Color.WHITE, true);
        LinearLayout.LayoutParams amountParams = OrderUi.params(-2, -2);
        amountParams.topMargin = OrderUi.dp(activity, 7);
        revenueCard.addView(amount, amountParams);
        orderCount = OrderUi.text(activity, "", 13, Color.rgb(255, 243, 231), true);
        LinearLayout.LayoutParams countParams = OrderUi.params(-2, -2);
        countParams.topMargin = OrderUi.dp(activity, 8);
        revenueCard.addView(orderCount, countParams);

        status = OrderUi.text(activity, "Đang tải dữ liệu…", 12, OrderUi.MUTED, false);
        LinearLayout.LayoutParams statusParams = OrderUi.params(-1, -2);
        statusParams.topMargin = OrderUi.dp(activity, 12);
        root.addView(status, statusParams);

        listTitle = OrderUi.text(activity, listTitleText(), 15, OrderUi.INK, true);
        LinearLayout.LayoutParams ltParams = OrderUi.params(-1, -2);
        ltParams.topMargin = OrderUi.dp(activity, 16);
        root.addView(listTitle, ltParams);

        LinearLayout ordersCard = OrderUi.card(activity);
        LinearLayout.LayoutParams ordersCardParams = OrderUi.params(-1, -2);
        ordersCardParams.topMargin = OrderUi.dp(activity, 8);
        root.addView(ordersCard, ordersCardParams);
        ordersList = OrderUi.column(activity);
        ordersCard.addView(ordersList, OrderUi.params(-1, -2));
        AdminTabBar.setContent(activity, scroll);

        refreshPeriodData(false);
    }

    private String revenueHeadingText() {
        return mode == PeriodMode.DAY
                ? "DOANH THU TRONG NGÀY"
                : (mode == PeriodMode.WEEK ? "DOANH THU TRONG TUẦN" : "DOANH THU TRONG THÁNG");
    }

    private String listTitleText() {
        return mode == PeriodMode.DAY ? "Đơn hàng trong ngày"
                : (mode == PeriodMode.WEEK ? "Chi tiết theo từng ngày trong tuần"
                : "Chi tiết theo ngày trong tháng");
    }

    private void refreshPeriodData(boolean animate) {
        if (root == null) { render(); return; }
        if (animate) UiMotion.beginDelayedTransition(root, 200);
        styleModeTab(dayTab, mode == PeriodMode.DAY);
        styleModeTab(weekTab, mode == PeriodMode.WEEK);
        styleModeTab(monthTab, mode == PeriodMode.MONTH);
        if (dateLabel != null) dateLabel.setText(formatPeriodLabel() + " ▾");
        if (revenueHeadingView != null) revenueHeadingView.setText(revenueHeadingText());
        if (listTitle != null) listTitle.setText(listTitleText());
        if (status != null) {
            status.setText("Đang tải dữ liệu…");
            status.setVisibility(android.view.View.VISIBLE);
        }

        int currentRequestId = ++requestId;
        SimpleDateFormat keyFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        String selectedKey = keyFormat.format(selectedDay.getTime());

        backendApi.getAdminOrders(new BackendApi.Callback<List<Order>>() {
            @Override public void onSuccess(List<Order> orders) {
                if (currentRequestId != requestId) return;
                Map<String, DaySummary> statsByDate = new HashMap<>();
                if (orders != null) for (Order order : orders) {
                    if (order.dateTime == null || !"\u0048o\u00e0n th\u00e0nh".equals(order.status)) continue;
                    String day = order.dateTime.substring(0, Math.min(10, order.dateTime.length()));
                    DaySummary summary = statsByDate.computeIfAbsent(day, ignored -> new DaySummary());
                    summary.orderCount++;
                    summary.revenue += order.getTotal();
                }
                status.setVisibility(android.view.View.GONE);
                if (mode == PeriodMode.DAY) {
                    DaySummary dayStats = statsByDate.get(selectedKey);
                    double dailyRevenue = dayStats == null ? 0 : dayStats.revenue;
                    long dailyOrderCount = dayStats == null ? 0 : dayStats.orderCount;
                    amount.setText(money(dailyRevenue));
                    orderCount.setText(dailyOrderCount + " \u0111\u01a1n h\u00e0ng");
                    loadDayOrders(selectedKey, currentRequestId);
                } else if (mode == PeriodMode.WEEK) {
                    populateWeekBreakdown(statsByDate);
                } else {
                    populateMonthBreakdown(statsByDate);
                }
            }

            @Override public void onError(BackendApi.ApiError error) {
                if (currentRequestId != requestId) return;
                amount.setText("\u2014");
                status.setText("Kh\u00f4ng t\u1ea3i \u0111\u01b0\u1ee3c th\u1ed1ng k\u00ea: " + error.message);
            }
        });
    }

    private void populateWeekBreakdown(Map<String, DaySummary> statsByDate) {
        ordersList.removeAllViews();
        Calendar monday = startOfSelectedWeek();
        SimpleDateFormat keyFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM", new Locale("vi", "VN"));
        String[] dayNames = {"Thứ 2", "Thứ 3", "Thứ 4", "Thứ 5", "Thứ 6", "Thứ 7", "Chủ nhật"};

        double totalRev = 0;
        long totalOrders = 0;
        for (int i = 0; i < 7; i++) {
            Calendar dayCal = (Calendar) monday.clone();
            dayCal.add(Calendar.DAY_OF_MONTH, i);
            String key = keyFormat.format(dayCal.getTime());
            DaySummary rowStats = statsByDate.get(key);
            double rev = rowStats == null ? 0 : rowStats.revenue;
            long count = rowStats == null ? 0 : rowStats.orderCount;
            totalRev += rev;
            totalOrders += count;

            if (i > 0) addDivider(ordersList);
            LinearLayout row = OrderUi.row(activity);
            row.setClickable(true);
            row.setFocusable(true);
            UiMotion.attachPressFeedback(row, 0.98f);
            row.setOnClickListener(v -> {
                selectedDay = dayCal;
                mode = PeriodMode.DAY;
                UiMotion.pulseSelection(dayTab);
                refreshPeriodData(true);
            });

            LinearLayout detail = OrderUi.column(activity);
            detail.addView(OrderUi.text(activity,
                    dayNames[i] + " (" + dateFormat.format(dayCal.getTime()) + ")",
                    14, OrderUi.INK, true));
            TextView sub = OrderUi.text(activity, count + " đơn hàng",
                    11, OrderUi.MUTED, false);
            LinearLayout.LayoutParams sp = OrderUi.params(-2, -2);
            sp.topMargin = OrderUi.dp(activity, 3);
            detail.addView(sub, sp);
            row.addView(detail, new LinearLayout.LayoutParams(0, -2, 1f));

            row.addView(OrderUi.text(activity, money(rev), 14, BROWN, true));
            ordersList.addView(row);
        }
        amount.setText(money(totalRev));
        orderCount.setText(totalOrders + " đơn hàng · TB " + money(totalRev / 7.0) + "/ngày");
        UiMotion.animateChildrenStaggered(ordersList, 8);
    }

    private void populateMonthBreakdown(Map<String, DaySummary> statsByDate) {
        ordersList.removeAllViews();
        Calendar cal = (Calendar) selectedDay.clone();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        int daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        SimpleDateFormat keyFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        SimpleDateFormat labelFormat = new SimpleDateFormat("EEEE, dd/MM", new Locale("vi", "VN"));

        double totalRev = 0;
        long totalOrders = 0;
        int activeDays = 0;
        for (int day = daysInMonth; day >= 1; day--) {
            Calendar dayCal = (Calendar) cal.clone();
            dayCal.set(Calendar.DAY_OF_MONTH, day);
            String key = keyFormat.format(dayCal.getTime());
            DaySummary rowStats = statsByDate.get(key);
            if (rowStats == null || (rowStats.revenue <= 0 && rowStats.orderCount <= 0)) {
                continue;
            }
            totalRev += rowStats.revenue;
            totalOrders += rowStats.orderCount;

            if (activeDays > 0) addDivider(ordersList);
            LinearLayout row = OrderUi.row(activity);
            row.setClickable(true);
            row.setFocusable(true);
            UiMotion.attachPressFeedback(row, 0.98f);
            row.setOnClickListener(v -> {
                selectedDay = dayCal;
                mode = PeriodMode.DAY;
                UiMotion.pulseSelection(dayTab);
                refreshPeriodData(true);
            });

            LinearLayout detail = OrderUi.column(activity);
            detail.addView(OrderUi.text(activity, labelFormat.format(dayCal.getTime()),
                    14, OrderUi.INK, true));
            TextView sub = OrderUi.text(activity, rowStats.orderCount + " đơn hàng",
                    11, OrderUi.MUTED, false);
            LinearLayout.LayoutParams sp = OrderUi.params(-2, -2);
            sp.topMargin = OrderUi.dp(activity, 3);
            detail.addView(sub, sp);
            row.addView(detail, new LinearLayout.LayoutParams(0, -2, 1f));

            row.addView(OrderUi.text(activity, money(rowStats.revenue), 14, BROWN, true));
            ordersList.addView(row);
            activeDays++;
        }

        amount.setText(money(totalRev));
        orderCount.setText(totalOrders + " đơn hàng");
        if (activeDays == 0) {
            ordersList.addView(OrderUi.text(activity, "Chưa có doanh thu trong tháng này.",
                    13, OrderUi.MUTED, false));
        } else {
            UiMotion.animateChildrenStaggered(ordersList, 8);
        }
    }

    private TextView modeTab(String label, PeriodMode targetMode) {
        TextView tab = OrderUi.text(activity, label, 13, BROWN, true);
        tab.setGravity(Gravity.CENTER);
        tab.setPadding(0, OrderUi.dp(activity, 10), 0, OrderUi.dp(activity, 10));
        styleModeTab(tab, mode == targetMode);
        UiMotion.attachPressFeedback(tab, 0.94f);
        tab.setOnClickListener(v -> {
            if (mode != targetMode) {
                mode = targetMode;
                UiMotion.pulseSelection(tab);
                refreshPeriodData(true);
            }
        });
        return tab;
    }

    private void styleModeTab(TextView tab, boolean active) {
        if (tab == null) return;
        tab.setTextColor(active ? Color.WHITE : BROWN);
        tab.setBackground(OrderUi.shape(active ? BROWN : Color.WHITE, OrderUi.dp(activity, 12)));
    }

    private void loadDayOrders(String selectedKey, int currentRequestId) {
        ordersList.removeAllViews();
        backendApi.getAdminOrders(new BackendApi.Callback<List<Order>>() {
            @Override public void onSuccess(List<Order> orders) {
                if (currentRequestId != requestId) return;
                int shown = 0;
                if (orders != null) for (Order order : orders) {
                    if (order.dateTime == null || !order.dateTime.startsWith(selectedKey)
                            || !"Hoàn thành".equals(order.status)) continue;
                    if (shown > 0) addDivider(ordersList);
                    LinearLayout row = OrderUi.row(activity);
                    row.setClickable(true);
                    row.setFocusable(true);
                    UiMotion.attachPressFeedback(row, 0.98f);
                    row.setOnClickListener(v -> navigator.showOrderDetail(order, RevenueScreen.this::render));
                    LinearLayout detail = OrderUi.column(activity);
                    detail.addView(OrderUi.text(activity, order.getDisplayCode() + " · " + order.customer,
                            14, OrderUi.INK, true));
                    TextView time = OrderUi.text(activity,
                            OrderUi.formatDateTime(order.dateTime),
                            11, OrderUi.MUTED, false);
                    LinearLayout.LayoutParams timeParams = OrderUi.params(-2, -2);
                    timeParams.topMargin = OrderUi.dp(activity, 3);
                    detail.addView(time, timeParams);
                    LinearLayout.LayoutParams detailParams = OrderUi.params(0, -2);
                    detailParams.weight = 1;
                    row.addView(detail, detailParams);
                    row.addView(OrderUi.text(activity, money(order.getTotal()), 14, BROWN, true));
                    ordersList.addView(row);
                    shown++;
                }
                if (shown == 0) {
                    ordersList.addView(OrderUi.text(activity, "Không có đơn hàng trong ngày này.",
                            13, OrderUi.MUTED, false));
                } else {
                    UiMotion.animateChildrenStaggered(ordersList, 8);
                }
            }

            @Override public void onError(BackendApi.ApiError error) {
                if (currentRequestId != requestId) return;
                ordersList.removeAllViews();
                ordersList.addView(OrderUi.text(activity, "Không tải được danh sách đơn: " + error.message,
                        12, OrderUi.MUTED, false));
            }
        });
    }

    private static final class DaySummary {
        long orderCount;
        double revenue;
    }

    private void addDivider(LinearLayout parent) {
        android.view.View divider = new android.view.View(activity);
        divider.setBackgroundColor(Color.rgb(238, 232, 225));
        LinearLayout.LayoutParams params = OrderUi.params(-1, OrderUi.dp(activity, 1));
        params.topMargin = OrderUi.dp(activity, 10);
        params.bottomMargin = OrderUi.dp(activity, 10);
        parent.addView(divider, params);
    }

    private TextView arrow(String glyph) {
        TextView view = OrderUi.text(activity, glyph, 26, BROWN, false);
        view.setGravity(Gravity.CENTER);
        view.setBackground(OrderUi.shape(Color.rgb(255, 248, 239), OrderUi.dp(activity, 12)));
        return view;
    }

    private Calendar startOfSelectedWeek() {
        Calendar monday = (Calendar) selectedDay.clone();
        monday.setFirstDayOfWeek(Calendar.MONDAY);
        int dayOfWeek = monday.get(Calendar.DAY_OF_WEEK);
        int offset = dayOfWeek == Calendar.SUNDAY ? -6 : (Calendar.MONDAY - dayOfWeek);
        monday.add(Calendar.DAY_OF_MONTH, offset);
        return monday;
    }

    private void shiftPeriod(int delta) {
        if (mode == PeriodMode.DAY) {
            selectedDay.add(Calendar.DAY_OF_MONTH, delta);
        } else if (mode == PeriodMode.WEEK) {
            selectedDay.add(Calendar.WEEK_OF_YEAR, delta);
        } else {
            selectedDay.add(Calendar.MONTH, delta);
        }
        Calendar today = Calendar.getInstance(new Locale("vi", "VN"));
        if (selectedDay.after(today)) selectedDay = today;
        render();
    }

    private String formatPeriodLabel() {
        if (mode == PeriodMode.DAY) {
            return new SimpleDateFormat("EEEE, dd/MM/yyyy", new Locale("vi", "VN"))
                    .format(selectedDay.getTime());
        }
        if (mode == PeriodMode.WEEK) {
            Calendar monday = startOfSelectedWeek();
            Calendar sunday = (Calendar) monday.clone();
            sunday.add(Calendar.DAY_OF_MONTH, 6);
            SimpleDateFormat df = new SimpleDateFormat("dd/MM", new Locale("vi", "VN"));
            SimpleDateFormat yf = new SimpleDateFormat("yyyy", new Locale("vi", "VN"));
            return "Tuần " + df.format(monday.getTime()) + " – " + df.format(sunday.getTime())
                    + "/" + yf.format(sunday.getTime());
        }
        return "Tháng " + new SimpleDateFormat("MM/yyyy", new Locale("vi", "VN"))
                .format(selectedDay.getTime());
    }

    private void openPeriodPicker() {
        if (mode == PeriodMode.MONTH) {
            openMonthYearPicker();
            return;
        }
        openStyledCalendarPicker();
    }

    private void openStyledCalendarPicker() {
        boolean weekMode = mode == PeriodMode.WEEK;
        Calendar today = Calendar.getInstance(new Locale("vi", "VN"));
        Calendar picked = (Calendar) selectedDay.clone();
        Calendar viewingMonth = (Calendar) selectedDay.clone();
        viewingMonth.set(Calendar.DAY_OF_MONTH, 1);

        LinearLayout root = OrderUi.column(activity);
        root.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 18),
                OrderUi.dp(activity, 20), OrderUi.dp(activity, 18));

        TextView eyebrow = OrderUi.text(activity,
                weekMode ? "CHỌN TUẦN" : "CHỌN NGÀY", 10, BROWN, true);
        eyebrow.setPadding(OrderUi.dp(activity, 10), OrderUi.dp(activity, 4),
                OrderUi.dp(activity, 10), OrderUi.dp(activity, 4));
        eyebrow.setBackground(OrderUi.shape(Color.rgb(247, 232, 216), OrderUi.dp(activity, 12)));
        root.addView(eyebrow, OrderUi.params(-2, -2));

        TextView title = OrderUi.text(activity,
                weekMode ? "Chọn tuần xem doanh thu" : "Chọn ngày xem doanh thu",
                18, OrderUi.INK, true);
        LinearLayout.LayoutParams tp = OrderUi.params(-1, -2);
        tp.topMargin = OrderUi.dp(activity, 8);
        root.addView(title, tp);

        // Month navigation row
        LinearLayout monthRow = OrderUi.row(activity);
        LinearLayout.LayoutParams mrp = OrderUi.params(-1, -2);
        mrp.topMargin = OrderUi.dp(activity, 14);
        root.addView(monthRow, mrp);

        TextView prevMonth = arrow("‹");
        monthRow.addView(prevMonth, OrderUi.params(OrderUi.dp(activity, 36), OrderUi.dp(activity, 36)));

        TextView monthLabel = OrderUi.text(activity, "", 14, OrderUi.INK, true);
        monthLabel.setGravity(Gravity.CENTER);
        monthRow.addView(monthLabel, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView nextMonth = arrow("›");
        monthRow.addView(nextMonth, OrderUi.params(OrderUi.dp(activity, 36), OrderUi.dp(activity, 36)));

        // Weekday header
        LinearLayout weekHeader = OrderUi.row(activity);
        LinearLayout.LayoutParams whp = OrderUi.params(-1, -2);
        whp.topMargin = OrderUi.dp(activity, 12);
        root.addView(weekHeader, whp);
        String[] headers = {"T2", "T3", "T4", "T5", "T6", "T7", "CN"};
        for (String h : headers) {
            TextView tv = OrderUi.text(activity, h, 11, OrderUi.MUTED, true);
            tv.setGravity(Gravity.CENTER);
            weekHeader.addView(tv, new LinearLayout.LayoutParams(0, -2, 1f));
        }

        LinearLayout grid = OrderUi.column(activity);
        LinearLayout.LayoutParams gp = OrderUi.params(-1, -2);
        gp.topMargin = OrderUi.dp(activity, 6);
        root.addView(grid, gp);

        TextView selectedSummary = OrderUi.text(activity, "", 12, BROWN, true);
        selectedSummary.setGravity(Gravity.CENTER);
        selectedSummary.setPadding(OrderUi.dp(activity, 10), OrderUi.dp(activity, 8),
                OrderUi.dp(activity, 10), OrderUi.dp(activity, 8));
        selectedSummary.setBackground(OrderUi.shape(Color.rgb(250, 246, 242), OrderUi.dp(activity, 10)));
        LinearLayout.LayoutParams ssp = OrderUi.params(-1, -2);
        ssp.topMargin = OrderUi.dp(activity, 10);
        root.addView(selectedSummary, ssp);

        Runnable[] rebuildGrid = new Runnable[1];
        rebuildGrid[0] = () -> {
            SimpleDateFormat mf = new SimpleDateFormat("'Tháng' MM/yyyy", new Locale("vi", "VN"));
            monthLabel.setText(mf.format(viewingMonth.getTime()));

            if (weekMode) {
                Calendar mon = (Calendar) picked.clone();
                mon.setFirstDayOfWeek(Calendar.MONDAY);
                int dow = mon.get(Calendar.DAY_OF_WEEK);
                mon.add(Calendar.DAY_OF_MONTH, dow == Calendar.SUNDAY ? -6 : (Calendar.MONDAY - dow));
                Calendar sun = (Calendar) mon.clone();
                sun.add(Calendar.DAY_OF_MONTH, 6);
                SimpleDateFormat df = new SimpleDateFormat("dd/MM/yyyy", new Locale("vi", "VN"));
                selectedSummary.setText("Tuần: " + df.format(mon.getTime()) + " – " + df.format(sun.getTime()));
            } else {
                SimpleDateFormat df = new SimpleDateFormat("EEEE, dd/MM/yyyy", new Locale("vi", "VN"));
                selectedSummary.setText(df.format(picked.getTime()));
            }

            grid.removeAllViews();
            Calendar cursor = (Calendar) viewingMonth.clone();
            int firstDow = cursor.get(Calendar.DAY_OF_WEEK);
            int leadingEmpty = firstDow == Calendar.SUNDAY ? 6 : (firstDow - Calendar.MONDAY);
            int daysInMonth = cursor.getActualMaximum(Calendar.DAY_OF_MONTH);
            int targetMonth = viewingMonth.get(Calendar.MONTH);
            int targetYear = viewingMonth.get(Calendar.YEAR);

            // Compute picked week bounds for weekMode highlighting
            Calendar pickedMon = (Calendar) picked.clone();
            int pdow = pickedMon.get(Calendar.DAY_OF_WEEK);
            pickedMon.add(Calendar.DAY_OF_MONTH, pdow == Calendar.SUNDAY ? -6 : (Calendar.MONDAY - pdow));
            Calendar pickedSun = (Calendar) pickedMon.clone();
            pickedSun.add(Calendar.DAY_OF_MONTH, 6);

            int cell = 0;
            int totalCells = ((leadingEmpty + daysInMonth + 6) / 7) * 7;
            LinearLayout currentRow = null;
            for (int i = 0; i < totalCells; i++) {
                if (i % 7 == 0) {
                    currentRow = OrderUi.row(activity);
                    LinearLayout.LayoutParams rp = OrderUi.params(-1, -2);
                    rp.topMargin = OrderUi.dp(activity, 4);
                    grid.addView(currentRow, rp);
                }
                int dayNum = i - leadingEmpty + 1;
                TextView cellView = new TextView(activity);
                cellView.setGravity(Gravity.CENTER);
                cellView.setTextSize(13);
                LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, OrderUi.dp(activity, 36), 1f);
                cp.setMargins(OrderUi.dp(activity, 2), 0, OrderUi.dp(activity, 2), 0);

                if (dayNum < 1 || dayNum > daysInMonth) {
                    cellView.setText("");
                    currentRow.addView(cellView, cp);
                    continue;
                }

                Calendar cellCal = Calendar.getInstance(new Locale("vi", "VN"));
                cellCal.set(targetYear, targetMonth, dayNum, 12, 0, 0);
                boolean isFuture = isAfterDay(cellCal, today);
                boolean isPickedDay = sameDay(cellCal, picked);
                boolean isToday = sameDay(cellCal, today);
                boolean inPickedWeek = weekMode && !isBeforeDay(cellCal, pickedMon) && !isAfterDay(cellCal, pickedSun);

                cellView.setText(String.valueOf(dayNum));
                if (isFuture) {
                    cellView.setTextColor(Color.rgb(200, 192, 185));
                } else if (isPickedDay) {
                    cellView.setTextColor(Color.WHITE);
                    cellView.setTypeface(null, android.graphics.Typeface.BOLD);
                    cellView.setBackground(OrderUi.shape(BROWN, OrderUi.dp(activity, 10)));
                } else if (inPickedWeek) {
                    cellView.setTextColor(BROWN);
                    cellView.setTypeface(null, android.graphics.Typeface.BOLD);
                    cellView.setBackground(OrderUi.shape(Color.rgb(247, 232, 216), OrderUi.dp(activity, 10)));
                } else if (isToday) {
                    cellView.setTextColor(BROWN);
                    cellView.setTypeface(null, android.graphics.Typeface.BOLD);
                    GradientDrawable ring = new GradientDrawable();
                    ring.setColor(Color.rgb(255, 248, 239));
                    ring.setCornerRadius(OrderUi.dp(activity, 10));
                    ring.setStroke(OrderUi.dp(activity, 1), BROWN);
                    cellView.setBackground(ring);
                } else {
                    cellView.setTextColor(OrderUi.INK);
                }

                if (!isFuture) {
                    cellView.setClickable(true);
                    cellView.setFocusable(true);
                    cellView.setOnClickListener(v -> {
                        picked.set(targetYear, targetMonth, dayNum);
                        rebuildGrid[0].run();
                    });
                }
                currentRow.addView(cellView, cp);
                cell++;
            }
        };

        prevMonth.setOnClickListener(v -> {
            viewingMonth.add(Calendar.MONTH, -1);
            rebuildGrid[0].run();
        });
        nextMonth.setOnClickListener(v -> {
            Calendar next = (Calendar) viewingMonth.clone();
            next.add(Calendar.MONTH, 1);
            if (next.get(Calendar.YEAR) < today.get(Calendar.YEAR)
                    || (next.get(Calendar.YEAR) == today.get(Calendar.YEAR)
                    && next.get(Calendar.MONTH) <= today.get(Calendar.MONTH))) {
                viewingMonth.add(Calendar.MONTH, 1);
                rebuildGrid[0].run();
            }
        });

        rebuildGrid[0].run();

        AlertDialog dialog = new AlertDialog.Builder(activity).setView(root).create();

        LinearLayout actions = OrderUi.row(activity);
        LinearLayout.LayoutParams ap = OrderUi.params(-1, -2);
        ap.topMargin = OrderUi.dp(activity, 14);
        root.addView(actions, ap);

        TextView todayBtn = OrderUi.text(activity, weekMode ? "Tuần này" : "Hôm nay", 13, BROWN, true);
        todayBtn.setGravity(Gravity.CENTER);
        todayBtn.setPadding(0, OrderUi.dp(activity, 11), 0, OrderUi.dp(activity, 11));
        todayBtn.setBackground(OrderUi.shape(Color.rgb(247, 232, 216), OrderUi.dp(activity, 12)));
        todayBtn.setOnClickListener(v -> {
            selectedDay = Calendar.getInstance(new Locale("vi", "VN"));
            dialog.dismiss();
            render();
        });
        actions.addView(todayBtn, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView cancel = OrderUi.text(activity, "Hủy", 13, OrderUi.INK, true);
        cancel.setGravity(Gravity.CENTER);
        cancel.setPadding(0, OrderUi.dp(activity, 11), 0, OrderUi.dp(activity, 11));
        cancel.setBackground(OrderUi.shape(Color.rgb(243, 237, 231), OrderUi.dp(activity, 12)));
        cancel.setOnClickListener(v -> dialog.dismiss());
        LinearLayout.LayoutParams canP = new LinearLayout.LayoutParams(0, -2, 0.8f);
        canP.leftMargin = OrderUi.dp(activity, 8);
        actions.addView(cancel, canP);

        TextView confirm = OrderUi.text(activity, "Xem", 13, Color.WHITE, true);
        confirm.setGravity(Gravity.CENTER);
        confirm.setPadding(0, OrderUi.dp(activity, 11), 0, OrderUi.dp(activity, 11));
        confirm.setBackground(OrderUi.shape(BROWN, OrderUi.dp(activity, 12)));
        confirm.setOnClickListener(v -> {
            selectedDay = picked;
            dialog.dismiss();
            render();
        });
        LinearLayout.LayoutParams conP = new LinearLayout.LayoutParams(0, -2, 1f);
        conP.leftMargin = OrderUi.dp(activity, 8);
        actions.addView(confirm, conP);

        dialog.setOnShowListener(ignored -> AdminDialogs.applyRoundedWindow(activity, dialog));
        dialog.show();
    }

    private boolean sameDay(Calendar a, Calendar b) {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
                && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR);
    }

    private boolean isAfterDay(Calendar a, Calendar b) {
        if (a.get(Calendar.YEAR) != b.get(Calendar.YEAR)) {
            return a.get(Calendar.YEAR) > b.get(Calendar.YEAR);
        }
        return a.get(Calendar.DAY_OF_YEAR) > b.get(Calendar.DAY_OF_YEAR);
    }

    private boolean isBeforeDay(Calendar a, Calendar b) {
        if (a.get(Calendar.YEAR) != b.get(Calendar.YEAR)) {
            return a.get(Calendar.YEAR) < b.get(Calendar.YEAR);
        }
        return a.get(Calendar.DAY_OF_YEAR) < b.get(Calendar.DAY_OF_YEAR);
    }

    private void openMonthYearPicker() {
        Calendar now = Calendar.getInstance(new Locale("vi", "VN"));
        int currentYear = now.get(Calendar.YEAR);
        int currentMonth = now.get(Calendar.MONTH) + 1;

        LinearLayout root = OrderUi.column(activity);
        root.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 18),
                OrderUi.dp(activity, 20), OrderUi.dp(activity, 18));
        root.addView(OrderUi.text(activity, "Chọn tháng và năm", 17, OrderUi.INK, true));

        LinearLayout pickers = OrderUi.row(activity);
        LinearLayout.LayoutParams pp = OrderUi.params(-1, -2);
        pp.topMargin = OrderUi.dp(activity, 12);
        root.addView(pickers, pp);

        NumberPicker monthPicker = new NumberPicker(activity);
        monthPicker.setMinValue(1);
        monthPicker.setMaxValue(12);
        monthPicker.setValue(selectedDay.get(Calendar.MONTH) + 1);
        monthPicker.setFormatter(v -> "Tháng " + v);
        pickers.addView(monthPicker, new LinearLayout.LayoutParams(0, -2, 1f));

        NumberPicker yearPicker = new NumberPicker(activity);
        yearPicker.setMinValue(2020);
        yearPicker.setMaxValue(currentYear);
        yearPicker.setValue(Math.min(currentYear, Math.max(2020, selectedDay.get(Calendar.YEAR))));
        LinearLayout.LayoutParams yp = new LinearLayout.LayoutParams(0, -2, 1f);
        yp.leftMargin = OrderUi.dp(activity, 12);
        pickers.addView(yearPicker, yp);

        AlertDialog dialog = new AlertDialog.Builder(activity).setView(root).create();

        LinearLayout actions = OrderUi.row(activity);
        LinearLayout.LayoutParams ap = OrderUi.params(-1, -2);
        ap.topMargin = OrderUi.dp(activity, 16);
        root.addView(actions, ap);

        TextView cancel = OrderUi.text(activity, "Hủy", 14, OrderUi.INK, true);
        cancel.setGravity(Gravity.CENTER);
        cancel.setPadding(0, OrderUi.dp(activity, 11), 0, OrderUi.dp(activity, 11));
        cancel.setBackground(OrderUi.shape(Color.rgb(243, 237, 231), OrderUi.dp(activity, 12)));
        cancel.setOnClickListener(v -> dialog.dismiss());
        actions.addView(cancel, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView confirm = OrderUi.text(activity, "Xem tháng này", 14, Color.WHITE, true);
        confirm.setGravity(Gravity.CENTER);
        confirm.setPadding(0, OrderUi.dp(activity, 11), 0, OrderUi.dp(activity, 11));
        confirm.setBackground(OrderUi.shape(BROWN, OrderUi.dp(activity, 12)));
        confirm.setOnClickListener(v -> {
            int y = yearPicker.getValue();
            int m = monthPicker.getValue();
            if (y == currentYear && m > currentMonth) m = currentMonth;
            selectedDay.set(Calendar.YEAR, y);
            selectedDay.set(Calendar.MONTH, m - 1);
            selectedDay.set(Calendar.DAY_OF_MONTH, 1);
            dialog.dismiss();
            render();
        });
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1.2f);
        cp.leftMargin = OrderUi.dp(activity, 10);
        actions.addView(confirm, cp);

        dialog.setOnShowListener(ignored -> AdminDialogs.applyRoundedWindow(activity, dialog));
        dialog.show();
    }

    private String money(double value) {
        return OrderUi.money((int) Math.round(value));
    }
}
