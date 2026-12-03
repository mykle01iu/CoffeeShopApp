package com.example.myapplication.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.example.myapplication.data.BackendApi;
import com.example.myapplication.model.Order;

import java.util.List;

public class OrderDetailScreen {
    private final Activity activity;
    private final Navigator navigator;
    private final Order order;
    private final BackendApi backendApi;
    private LinearLayout historySection;
    private LinearLayout statusRow;
    private LinearLayout statusCard;
    private LinearLayout progressIndicator;
    private TextView updateStatusButton;
    private String currentStatus;

    public OrderDetailScreen(Activity activity, Navigator navigator, Order order, BackendApi backendApi) {
        this.activity = activity;
        this.navigator = navigator;
        this.order = order;
        this.backendApi = backendApi;
        this.currentStatus = order.status;
    }

    public void show() {
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(OrderUi.BG);
        LinearLayout root = OrderUi.column(activity);
        root.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 18), OrderUi.dp(activity, 20), OrderUi.dp(activity, 28));
        scroll.addView(root);

        LinearLayout header = OrderUi.row(activity);
        TextView back = OrderUi.text(activity, "‹", 32, OrderUi.INK, false);
        back.setGravity(Gravity.CENTER);
        back.setBackground(OrderUi.shape(Color.WHITE, OrderUi.dp(activity, 14)));
        header.addView(back, OrderUi.params(OrderUi.dp(activity, 44), OrderUi.dp(activity, 44)));
        back.setOnClickListener(v -> navigator.showOrders());
        LinearLayout heading = OrderUi.column(activity);
        heading.addView(OrderUi.text(activity, "CHI TIẾT ĐƠN", 10, OrderUi.COFFEE, true));
        heading.addView(OrderUi.text(activity, order.id, 19, OrderUi.INK, true));
        LinearLayout.LayoutParams headingParams = OrderUi.params(0, -2);
        headingParams.weight = 1;
        headingParams.leftMargin = OrderUi.dp(activity, 12);
        header.addView(heading, headingParams);
        root.addView(header);

        statusCard = OrderUi.card(activity);
        LinearLayout.LayoutParams statusParams = OrderUi.params(-1, -2);
        statusParams.topMargin = OrderUi.dp(activity, 18);
        statusRow = OrderUi.row(activity);
        renderStatusRow();
        statusCard.addView(statusRow);
        renderProgressIndicator();
        if (hasNextStatus()) {
            updateStatusButton = OrderUi.text(activity, nextActionLabel(), 13, Color.WHITE, true);
            updateStatusButton.setGravity(Gravity.CENTER);
            updateStatusButton.setPadding(0, OrderUi.dp(activity, 11), 0, OrderUi.dp(activity, 11));
            updateStatusButton.setBackground(OrderUi.shape(OrderUi.COFFEE, OrderUi.dp(activity, 12)));
            LinearLayout.LayoutParams actionParams = OrderUi.params(-1, -2);
            actionParams.topMargin = OrderUi.dp(activity, 14);
            statusCard.addView(updateStatusButton, actionParams);
            updateStatusButton.setOnClickListener(v -> showStatusChoices());
        }
        root.addView(statusCard, statusParams);

        historySection = section("Lịch sử trạng thái");
        TextView historyLoading = OrderUi.text(activity, "Đang tải lịch sử...", 12, OrderUi.MUTED, false);
        LinearLayout.LayoutParams historyLoadingParams = OrderUi.params(-1, -2);
        historyLoadingParams.topMargin = OrderUi.dp(activity, 12);
        historySection.addView(historyLoading, historyLoadingParams);
        addSection(root, historySection);
        loadHistory();

        LinearLayout customer = section("Khách hàng");
        addInfo(customer, "Tên khách", order.customer);
        if (!order.customerEmail.isEmpty()) addInfo(customer, "Email", order.customerEmail);
        addSection(root, customer);

        LinearLayout products = section("Sản phẩm trong đơn");
        for (Order.Item item : order.items) {
            LinearLayout line = OrderUi.row(activity);
            LinearLayout productInfo = OrderUi.column(activity);
            productInfo.addView(OrderUi.text(activity, item.name, 13, OrderUi.INK, true));
            TextView quantity = OrderUi.text(activity, item.quantity + " × " + OrderUi.money(item.unitPrice), 12, OrderUi.MUTED, false);
            LinearLayout.LayoutParams q = OrderUi.params(-2, -2);
            q.topMargin = OrderUi.dp(activity, 4);
            productInfo.addView(quantity, q);
            LinearLayout.LayoutParams productParams = OrderUi.params(0, -2);
            productParams.weight = 1;
            line.addView(productInfo, productParams);
            line.addView(OrderUi.text(activity, OrderUi.money(item.quantity * item.unitPrice), 13, OrderUi.INK, true));
            products.addView(line);
            ViewDivider.add(products, activity);
        }
        addSection(root, products);

        LinearLayout payment = section("Tổng đơn hàng");
        LinearLayout totalRow = OrderUi.row(activity);
        TextView totalLabel = OrderUi.text(activity, "Tổng tiền", 14, OrderUi.INK, true);
        LinearLayout.LayoutParams totalLabelParams = OrderUi.params(0, -2);
        totalLabelParams.weight = 1;
        totalRow.addView(totalLabel, totalLabelParams);
        totalRow.addView(OrderUi.text(activity, OrderUi.money(order.getTotal()), 17, OrderUi.COFFEE, true));
        LinearLayout.LayoutParams totalParams = OrderUi.params(-1, -2);
        totalParams.topMargin = OrderUi.dp(activity, 12);
        payment.addView(totalRow, totalParams);
        addSection(root, payment);

        activity.setContentView(scroll);
    }

    private long orderId() {
        return Long.parseLong(order.id.replace("#", ""));
    }

    private boolean hasNextStatus() {
        return "Chờ xác nhận".equals(currentStatus) || "Đang chuẩn bị".equals(currentStatus);
    }

    private String nextActionLabel() {
        return "Chờ xác nhận".equals(currentStatus) ? "Chuyển sang đang chuẩn bị" : "Đánh dấu hoàn thành";
    }

    private void renderStatusRow() {
        statusRow.removeAllViews();
        LinearLayout info = OrderUi.column(activity);
        info.addView(OrderUi.text(activity, "Trạng thái đơn hàng", 12, OrderUi.MUTED, false));
        TextView date = OrderUi.text(activity, order.dateTime, 13, OrderUi.INK, true);
        LinearLayout.LayoutParams dateParams = OrderUi.params(-2, -2);
        dateParams.topMargin = OrderUi.dp(activity, 5);
        info.addView(date, dateParams);
        LinearLayout.LayoutParams infoParams = OrderUi.params(0, -2);
        infoParams.weight = 1;
        statusRow.addView(info, infoParams);
        statusRow.addView(OrderUi.badge(activity, currentStatus));
    }

    private void renderProgressIndicator() {
        if (progressIndicator != null) statusCard.removeView(progressIndicator);
        progressIndicator = OrderUi.column(activity);
        LinearLayout.LayoutParams params = OrderUi.params(-1, -2);
        params.topMargin = OrderUi.dp(activity, 18);
        if ("Đã hủy".equals(currentStatus)) {
            TextView label = OrderUi.text(activity, "Đơn đã hủy", 13, Color.rgb(160, 54, 48), true);
            label.setPadding(OrderUi.dp(activity, 12), OrderUi.dp(activity, 10), OrderUi.dp(activity, 12), OrderUi.dp(activity, 10));
            label.setBackground(OrderUi.shape(Color.rgb(252, 226, 224), OrderUi.dp(activity, 10)));
            progressIndicator.addView(label);
        } else {
            String[] labels = {"Chờ xác nhận", "Đang chuẩn bị", "Hoàn thành"};
            int active = "Chờ xác nhận".equals(currentStatus) ? 0 : "Đang chuẩn bị".equals(currentStatus) ? 1 : 2;
            LinearLayout row = OrderUi.row(activity);
            for (int i = 0; i < labels.length; i++) {
                int color = i <= active ? progressColor(i) : Color.rgb(205, 198, 191);
                LinearLayout step = OrderUi.column(activity);
                step.setGravity(Gravity.CENTER);
                TextView dot = OrderUi.text(activity, i < active ? "✓" : "•", 18, color, true);
                dot.setGravity(Gravity.CENTER);
                step.addView(dot, OrderUi.params(-1, OrderUi.dp(activity, 24)));
                TextView text = OrderUi.text(activity, labels[i], 10, color, i == active);
                text.setGravity(Gravity.CENTER);
                step.addView(text);
                LinearLayout.LayoutParams stepParams = OrderUi.params(0, -2);
                stepParams.weight = 1;
                row.addView(step, stepParams);
            }
            progressIndicator.addView(row);
        }
        statusCard.addView(progressIndicator, 1, params);
    }

    private int progressColor(int step) {
        switch (step) {
            case 0: return Color.rgb(143, 94, 0);
            case 1: return Color.rgb(40, 104, 170);
            default: return Color.rgb(39, 112, 65);
        }
    }

    private void showStatusChoices() {
        final String[] statuses;
        final String[] labels;
        if ("Chờ xác nhận".equals(currentStatus)) {
            statuses = new String[]{"PREPARING", "CANCELLED"};
            labels = new String[]{"Đang chuẩn bị", "Đã hủy"};
        } else {
            statuses = new String[]{"COMPLETED", "CANCELLED"};
            labels = new String[]{"Hoàn thành", "Đã hủy"};
        }
        AdminDialogs.choose(activity, "Chuyển trạng thái đơn", labels,
                which -> confirmStatusChange(statuses[which], labels[which]));
    }

    private void confirmStatusChange(String status, String label) {
        new AlertDialog.Builder(activity)
                .setTitle("Xác nhận cập nhật")
                .setMessage("Chuyển đơn " + order.id + " sang " + label + "?")
                .setNegativeButton("Quay lại", null)
                .setPositiveButton("Xác nhận", (dialog, which) -> updateStatus(status))
                .show();
    }

    private void updateStatus(String status) {
        if (updateStatusButton != null) updateStatusButton.setEnabled(false);
        backendApi.updateOrderStatus(orderId(), status, new BackendApi.Callback<String>() {
            @Override public void onSuccess(String result) {
                currentStatus = displayStatus(result);
                renderStatusRow();
                renderProgressIndicator();
                if (!hasNextStatus() && updateStatusButton != null) {
                    statusCard.removeView(updateStatusButton);
                    updateStatusButton = null;
                } else if (updateStatusButton != null) {
                    updateStatusButton.setText(nextActionLabel());
                    updateStatusButton.setEnabled(true);
                }
                Toast.makeText(activity, "Đơn đã chuyển sang " + currentStatus + ".", Toast.LENGTH_SHORT).show();
                loadHistory();
            }
            @Override public void onError(BackendApi.ApiError error) {
                if (updateStatusButton != null) updateStatusButton.setEnabled(true);
                Toast.makeText(activity, "Không cập nhật được: " + error.message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private String displayStatus(String status) {
        switch (status) {
            case "PENDING": return "Chờ xác nhận";
            case "PREPARING": return "Đang chuẩn bị";
            case "COMPLETED": return "Hoàn thành";
            case "CANCELLED": return "Đã hủy";
            default: return status;
        }
    }

    private void loadHistory() {
        backendApi.getOrderHistory(orderId(), new BackendApi.Callback<List<String>>() {
            @Override public void onSuccess(List<String> history) {
                historySection.removeAllViews();
                if (history == null || history.isEmpty()) {
                    historySection.addView(OrderUi.text(activity, "Chưa có lịch sử trạng thái.", 12, OrderUi.MUTED, false));
                    return;
                }
                for (String entry : history) {
                    TextView row = OrderUi.text(activity, "•  " + entry, 12, OrderUi.INK, false);
                    LinearLayout.LayoutParams params = OrderUi.params(-1, -2);
                    params.topMargin = OrderUi.dp(activity, 10);
                    historySection.addView(row, params);
                }
            }
            @Override public void onError(BackendApi.ApiError error) {
                historySection.removeAllViews();
                historySection.addView(OrderUi.text(activity, "Không tải được lịch sử: " + error.message,
                        12, OrderUi.MUTED, false));
            }
        });
    }

    private LinearLayout section(String title) {
        LinearLayout card = OrderUi.card(activity);
        TextView heading = OrderUi.text(activity, title, 16, OrderUi.INK, true);
        card.addView(heading);
        return card;
    }

    private void addSection(LinearLayout root, LinearLayout section) {
        LinearLayout.LayoutParams p = OrderUi.params(-1, -2);
        p.topMargin = OrderUi.dp(activity, 12);
        root.addView(section, p);
    }

    private void addInfo(LinearLayout parent, String label, String value) {
        LinearLayout row = OrderUi.row(activity);
        TextView left = OrderUi.text(activity, label, 12, OrderUi.MUTED, false);
        LinearLayout.LayoutParams lp = OrderUi.params(OrderUi.dp(activity, 112), -2);
        row.addView(left, lp);
        TextView right = OrderUi.text(activity, value, 12, OrderUi.INK, true);
        right.setGravity(Gravity.END);
        LinearLayout.LayoutParams rightParams = OrderUi.params(0, -2);
        rightParams.weight = 1;
        row.addView(right, rightParams);
        LinearLayout.LayoutParams rowParams = OrderUi.params(-1, -2);
        rowParams.topMargin = OrderUi.dp(activity, 12);
        parent.addView(row, rowParams);
    }

    private static final class ViewDivider {
        static void add(LinearLayout parent, Activity activity) {
            android.view.View divider = new android.view.View(activity);
            divider.setBackgroundColor(Color.rgb(238, 232, 225));
            LinearLayout.LayoutParams p = OrderUi.params(-1, OrderUi.dp(activity, 1));
            p.topMargin = OrderUi.dp(activity, 11);
            p.bottomMargin = OrderUi.dp(activity, 11);
            parent.addView(divider, p);
        }
    }
}
