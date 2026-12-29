package com.example.myapplication.ui;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.myapplication.R;
import com.example.myapplication.data.BackendApi;
import com.example.myapplication.model.Order;
import com.example.myapplication.model.UserProfile;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Admin customer directory showing name, phone, and order count. */
public class UserDirectoryScreen {
    private final Activity activity;
    private final Navigator navigator;
    private final BackendApi api;
    private final List<UserProfile> users = new ArrayList<>();
    private final List<Order> orders = new ArrayList<>();
    private LinearLayout userList;
    private TextView summary;
    private EditText search;
    private String loadError;
    private boolean loading;
    private boolean ordersFinished;
    private int pendingCustomerId;

    public UserDirectoryScreen(Activity activity, Navigator navigator, BackendApi api) {
        this(activity, navigator, api, -1);
    }

    public UserDirectoryScreen(Activity activity, Navigator navigator, BackendApi api,
                               int initialCustomerId) {
        this.activity = activity;
        this.navigator = navigator;
        this.api = api;
        this.pendingCustomerId = initialCustomerId;
    }

    public void show() {
        ScrollView scroll = new ScrollView(activity);
        scroll.setId(R.id.user_directory_screen);
        scroll.setFillViewport(true);
        OrderUi.applyBackground(scroll);
        LinearLayout root = column();
        root.setPadding(dp(20), dp(18), dp(20), dp(28));
        scroll.addView(root);

        LinearLayout header = row();
        TextView back = text("‹", 32, Color.rgb(46, 36, 31), false);
        back.setGravity(Gravity.CENTER);
        back.setBackground(shape(Color.WHITE, 14));
        header.addView(back, params(dp(44), dp(44)));
        UiMotion.attachPressFeedback(back, 0.92f);
        back.setOnClickListener(v -> {
            AdminTabBar.setNextTransition(activity, UiMotion.TransitionType.POP);
            navigator.showMore();
        });

        LinearLayout heading = column();
        heading.addView(text("Khách hàng", 24, Color.rgb(46, 36, 31), true));
        summary = text("Đang tải danh sách khách hàng...", 13, Color.rgb(136, 125, 117), false);
        LinearLayout.LayoutParams summaryParams = params(-1, -2);
        summaryParams.topMargin = dp(2);
        heading.addView(summary, summaryParams);

        LinearLayout.LayoutParams headingParams = params(0, -2);
        headingParams.leftMargin = dp(12);
        headingParams.weight = 1;
        header.addView(heading, headingParams);
        root.addView(header);

        LinearLayout searchBox = row();
        searchBox.setBackgroundResource(R.drawable.input_bg);
        searchBox.setPadding(dp(14), 0, dp(14), 0);
        LinearLayout.LayoutParams searchParams = params(-1, dp(46));
        searchParams.topMargin = dp(16);
        root.addView(searchBox, searchParams);

        search = new EditText(activity);
        search.setBackgroundColor(Color.TRANSPARENT);
        search.setSingleLine(true);
        search.setTextSize(14);
        search.setTextColor(Color.rgb(46, 36, 31));
        search.setHintTextColor(Color.rgb(136, 125, 117));
        search.setHint("Tìm theo tên hoặc số điện thoại");
        searchBox.addView(search, new LinearLayout.LayoutParams(0, -1, 1f));

        userList = column();
        LinearLayout.LayoutParams listParams = params(-1, -2);
        listParams.topMargin = dp(14);
        root.addView(userList, listParams);

        AdminTabBar.setContent(activity, scroll);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { renderUsers(); }
            @Override public void afterTextChanged(Editable editable) { }
        });
        loadUsers();
    }

    private void loadUsers() {
        loading = true;
        ordersFinished = false;
        loadError = null;
        if (summary != null) summary.setText("Đang tải danh sách khách hàng...");
        api.getAdminUsers(new BackendApi.Callback<List<UserProfile>>() {
            @Override public void onSuccess(List<UserProfile> result) {
                if (!isVisible()) return;
                loading = false;
                users.clear();
                if (result != null) {
                    for (UserProfile user : result) {
                        if (!"ADMIN".equalsIgnoreCase(user.role)) {
                            users.add(user);
                        }
                    }
                }
                renderUsers();
                maybeOpenPendingCustomer();
            }

            @Override public void onError(BackendApi.ApiError error) {
                if (!isVisible()) return;
                loading = false;
                loadError = error.message;
                renderUsers();
            }
        });
        api.getAdminOrders(new BackendApi.Callback<List<Order>>() {
            @Override public void onSuccess(List<Order> result) {
                if (!isVisible()) return;
                ordersFinished = true;
                orders.clear();
                if (result != null) orders.addAll(result);
                if (!loading) {
                    renderUsers();
                    maybeOpenPendingCustomer();
                }
            }

            @Override public void onError(BackendApi.ApiError error) {
                if (!isVisible()) return;
                ordersFinished = true;
                if (!loading) maybeOpenPendingCustomer();
            }
        });
    }

    private void maybeOpenPendingCustomer() {
        if (pendingCustomerId <= 0 || loading || !ordersFinished || !isVisible()) return;
        int targetId = pendingCustomerId;
        pendingCustomerId = -1;
        for (UserProfile user : users) {
            if (user.id == targetId) {
                showCustomerDetailDialog(user, resolvePhone(user), ordersForUser(user));
                break;
            }
        }
    }

    private boolean isVisible() {
        return activity.findViewById(R.id.user_directory_screen) != null;
    }

    private void renderUsers() {
        if (userList == null || !isVisible()) return;
        userList.removeAllViews();
        if (loading) {
            summary.setText("Đang tải danh sách khách hàng...");
            return;
        }
        if (loadError != null) {
            summary.setText("Không tải được danh sách khách hàng");
            userList.addView(text("Lỗi: " + loadError, 13, Color.rgb(160, 54, 48), false));
            TextView retry = text("Thử lại", 13, Color.WHITE, true);
            retry.setGravity(Gravity.CENTER);
            retry.setPadding(0, dp(11), 0, dp(11));
            retry.setBackground(shape(Color.rgb(112, 69, 47), 12));
            LinearLayout.LayoutParams retryParams = params(-1, -2);
            retryParams.topMargin = dp(12);
            userList.addView(retry, retryParams);
            retry.setOnClickListener(v -> {
                summary.setText("Đang tải danh sách khách hàng...");
                userList.removeAllViews();
                loadUsers();
            });
            return;
        }
        if (users.isEmpty()) {
            summary.setText("0 khách hàng");
            addMessage("Chưa có khách hàng nào");
            return;
        }

        String query = search.getText().toString().trim().toLowerCase(Locale.ROOT);
        List<UserProfile> matches = new ArrayList<>();
        for (UserProfile user : users) {
            String phone = resolvePhone(user).toLowerCase(Locale.ROOT);
            String name = user.name == null ? "" : user.name.toLowerCase(Locale.ROOT);
            if (query.isEmpty() || name.contains(query) || phone.contains(query)) {
                matches.add(user);
            }
        }
        summary.setText(query.isEmpty()
                ? users.size() + " khách hàng"
                : matches.size() + "/" + users.size() + " khách hàng phù hợp");
        if (matches.isEmpty()) {
            addMessage("Không tìm thấy khách hàng phù hợp");
            return;
        }

        LinearLayout card = column();
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(Color.WHITE);
        cardBg.setCornerRadius(dp(18));
        cardBg.setStroke(dp(1), Color.rgb(240, 232, 225));
        card.setBackground(cardBg);
        userList.addView(card, params(-1, -2));

        for (int i = 0; i < matches.size(); i++) {
            if (i > 0) {
                View divider = new View(activity);
                divider.setBackgroundColor(Color.rgb(240, 232, 225));
                card.addView(divider, params(-1, dp(1)));
            }
            addCustomerRow(card, matches.get(i));
        }
        UiMotion.animateChildrenStaggered(card, 10);
    }

    private void addCustomerRow(LinearLayout container, UserProfile user) {
        LinearLayout rowView = row();
        rowView.setPadding(dp(16), dp(14), dp(16), dp(14));
        rowView.setClickable(true);
        rowView.setFocusable(true);

        String displayName = user.name == null || user.name.trim().isEmpty()
                ? "Khách hàng" : user.name.trim();
        TextView avatar = text(initialsOf(displayName), 14, Color.rgb(66, 75, 58), true);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(shape(Color.rgb(235, 239, 228), 21));
        rowView.addView(avatar, params(dp(42), dp(42)));

        LinearLayout info = column();
        LinearLayout.LayoutParams infoParams = params(0, -2);
        infoParams.leftMargin = dp(12);
        infoParams.rightMargin = dp(8);
        infoParams.weight = 1;
        rowView.addView(info, infoParams);

        info.addView(text(displayName, 15, Color.rgb(46, 36, 31), true));

        String phone = resolvePhone(user);
        List<Order> customerOrders = ordersForUser(user);
        int orderCount = customerOrders.size();
        String subtitle = (phone.isEmpty() ? "Chưa có SĐT" : phone) + "  •  " + orderCount + " đơn";
        TextView subView = text(subtitle, 12, Color.rgb(136, 125, 117), false);
        LinearLayout.LayoutParams subParams = params(-1, -2);
        subParams.topMargin = dp(3);
        info.addView(subView, subParams);

        rowView.addView(text("›", 20, Color.rgb(136, 125, 117), false));
        UiMotion.attachPressFeedback(rowView, 0.98f);
        rowView.setOnClickListener(v -> showCustomerDetailDialog(user, phone, customerOrders));
        container.addView(rowView, params(-1, -2));
    }

    private void showCustomerDetailDialog(UserProfile user, String phone, List<Order> customerOrders) {
        LinearLayout root = column();
        root.setPadding(dp(20), dp(20), dp(20), dp(18));

        String displayName = user.name == null || user.name.trim().isEmpty()
                ? "Khách hàng" : user.name.trim();
        LinearLayout header = row();
        TextView avatar = text(initialsOf(displayName), 18, Color.rgb(66, 75, 58), true);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(shape(Color.rgb(235, 239, 228), 24));
        header.addView(avatar, params(dp(48), dp(48)));

        LinearLayout info = column();
        LinearLayout.LayoutParams infoParams = params(0, -2);
        infoParams.leftMargin = dp(14);
        infoParams.weight = 1;
        header.addView(info, infoParams);
        info.addView(text(displayName, 18, Color.rgb(46, 36, 31), true));
        TextView sub = text(phone.isEmpty() ? "Chưa có số điện thoại" : phone,
                13, Color.rgb(136, 125, 117), false);
        LinearLayout.LayoutParams subParams = params(-1, -2);
        subParams.topMargin = dp(3);
        info.addView(sub, subParams);
        root.addView(header);

        int totalSpent = 0;
        for (Order order : customerOrders) {
            if (!"Đã hủy".equals(order.status)) totalSpent += order.getTotal();
        }
        LinearLayout statsRow = row();
        LinearLayout.LayoutParams statsParams = params(-1, -2);
        statsParams.topMargin = dp(14);
        root.addView(statsRow, statsParams);
        addStatPill(statsRow, "Số đơn", customerOrders.size() + " đơn", 0);
        addStatPill(statsRow, "Tổng chi tiêu", OrderUi.money(totalSpent), 8);

        TextView ordersLabel = text("LỊCH SỬ ĐƠN HÀNG", 11, Color.rgb(136, 125, 117), true);
        LinearLayout.LayoutParams labelParams = params(-1, -2);
        labelParams.topMargin = dp(16);
        labelParams.bottomMargin = dp(8);
        root.addView(ordersLabel, labelParams);

        ScrollView scroll = new ScrollView(activity);
        LinearLayout ordersContainer = column();
        scroll.addView(ordersContainer);
        int maxScrollHeight = dp(300);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(-1,
                customerOrders.size() > 2 ? maxScrollHeight : -2);
        root.addView(scroll, scrollParams);

        AlertDialog dialog = new AlertDialog.Builder(activity).setView(root).create();

        if (customerOrders.isEmpty()) {
            TextView empty = text("Khách hàng chưa có đơn hàng nào.", 13,
                    Color.rgb(136, 125, 117), false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(12), dp(18), dp(12), dp(18));
            empty.setBackground(shape(Color.rgb(250, 246, 242), 14));
            ordersContainer.addView(empty, params(-1, -2));
        } else {
            for (int i = 0; i < customerOrders.size(); i++) {
                Order order = customerOrders.get(i);
                LinearLayout orderCard = column();
                orderCard.setPadding(dp(13), dp(11), dp(13), dp(11));
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(Color.rgb(250, 246, 242));
                bg.setCornerRadius(dp(14));
                bg.setStroke(dp(1), Color.rgb(236, 226, 216));
                orderCard.setBackground(bg);

                LinearLayout top = row();
                TextView idView = text(order.getDisplayCode(), 14, Color.rgb(46, 36, 31), true);
                LinearLayout.LayoutParams idParams = params(0, -2);
                idParams.weight = 1;
                top.addView(idView, idParams);
                top.addView(OrderUi.badge(activity, order.status));
                orderCard.addView(top);

                String dateText = OrderUi.formatDateTime(order.dateTime);
                if (!dateText.isEmpty()) {
                    TextView dateView = text(dateText, 11, Color.rgb(136, 125, 117), false);
                    LinearLayout.LayoutParams dateParams = params(-1, -2);
                    dateParams.topMargin = dp(4);
                    orderCard.addView(dateView, dateParams);
                }

                if (!order.items.isEmpty()) {
                    TextView itemsView = text(order.getItemSummary(), 12,
                            Color.rgb(72, 59, 52), false);
                    itemsView.setMaxLines(2);
                    itemsView.setEllipsize(android.text.TextUtils.TruncateAt.END);
                    LinearLayout.LayoutParams itemsParams = params(-1, -2);
                    itemsParams.topMargin = dp(6);
                    orderCard.addView(itemsView, itemsParams);
                }

                LinearLayout bottom = row();
                LinearLayout.LayoutParams bottomParams = params(-1, -2);
                bottomParams.topMargin = dp(8);
                orderCard.addView(bottom, bottomParams);
                TextView totalView = text(OrderUi.money(order.getTotal()), 14,
                        Color.rgb(112, 69, 47), true);
                LinearLayout.LayoutParams totalParams = params(0, -2);
                totalParams.weight = 1;
                bottom.addView(totalView, totalParams);
                bottom.addView(text("Chi tiết  ›", 12, Color.rgb(112, 69, 47), true));

                orderCard.setClickable(true);
                orderCard.setFocusable(true);
                UiMotion.attachPressFeedback(orderCard, 0.97f);
                orderCard.setOnClickListener(v -> {
                    dialog.dismiss();
                    navigator.showCustomerOrderDetail(user.id, order);
                });

                LinearLayout.LayoutParams cardParams = params(-1, -2);
                if (i > 0) cardParams.topMargin = dp(8);
                ordersContainer.addView(orderCard, cardParams);
            }
        }

        TextView close = text("Đóng", 14, Color.WHITE, true);
        close.setGravity(Gravity.CENTER);
        close.setPadding(0, dp(12), 0, dp(12));
        close.setBackground(shape(Color.rgb(112, 69, 47), 14));
        close.setOnClickListener(v -> dialog.dismiss());
        LinearLayout.LayoutParams closeParams = params(-1, -2);
        closeParams.topMargin = dp(16);
        root.addView(close, closeParams);

        dialog.setOnShowListener(ignored -> AdminDialogs.applyRoundedWindow(activity, dialog));
        dialog.show();
    }

    private void addStatPill(LinearLayout parent, String label, String value, int leftMarginDp) {
        LinearLayout box = column();
        box.setPadding(dp(12), dp(10), dp(12), dp(10));
        box.setBackground(shape(Color.rgb(250, 246, 242), 12));
        box.addView(text(label, 11, Color.rgb(136, 125, 117), false));
        TextView valView = text(value, 14, Color.rgb(46, 36, 31), true);
        LinearLayout.LayoutParams valParams = params(-1, -2);
        valParams.topMargin = dp(2);
        box.addView(valView, valParams);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f);
        if (leftMarginDp > 0) p.leftMargin = dp(leftMarginDp);
        parent.addView(box, p);
    }

    private List<Order> ordersForUser(UserProfile user) {
        List<Order> result = new ArrayList<>();
        for (Order order : orders) {
            if (matchesUser(order, user)) result.add(order);
        }
        result.sort((a, b) -> {
            String ta = a.dateTime == null ? "" : a.dateTime;
            String tb = b.dateTime == null ? "" : b.dateTime;
            return tb.compareTo(ta);
        });
        return result;
    }

    private String resolvePhone(UserProfile user) {
        if (user.phone != null && !user.phone.trim().isEmpty()) return user.phone.trim();
        for (Order order : orders) {
            if (matchesUser(order, user) && order.phone != null && !order.phone.trim().isEmpty()) {
                return order.phone.trim();
            }
        }
        return "";
    }

    private boolean matchesUser(Order order, UserProfile user) {
        if (user.email != null && !user.email.trim().isEmpty()
                && order.customerEmail != null && !order.customerEmail.trim().isEmpty()) {
            return user.email.trim().equalsIgnoreCase(order.customerEmail.trim());
        }
        if (user.name != null && !user.name.trim().isEmpty()
                && order.customer != null && !order.customer.trim().isEmpty()) {
            return user.name.trim().equalsIgnoreCase(order.customer.trim());
        }
        return false;
    }

    private String initialsOf(String name) {
        String[] parts = name.trim().split("\\s+");
        if (parts.length >= 2) {
            return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1))
                    .toUpperCase(Locale.ROOT);
        }
        if (parts[0].length() >= 2) {
            return parts[0].substring(0, 2).toUpperCase(Locale.ROOT);
        }
        return parts[0].toUpperCase(Locale.ROOT);
    }

    private void addMessage(String message) {
        TextView empty = text(message, 14, Color.rgb(136, 125, 117), false);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(dp(12), dp(30), dp(12), dp(30));
        empty.setBackground(shape(Color.WHITE, 16));
        userList.addView(empty, params(-1, -2));
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private LinearLayout row() {
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(activity);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private GradientDrawable shape(int color, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        return drawable;
    }

    private int dp(int value) { return UiUtils.dp(activity, value); }

    private LinearLayout.LayoutParams params(int width, int height) {
        return new LinearLayout.LayoutParams(width, height);
    }
}
