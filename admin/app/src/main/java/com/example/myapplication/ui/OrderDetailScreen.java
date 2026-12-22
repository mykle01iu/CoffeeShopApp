package com.example.myapplication.ui;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.example.myapplication.data.BackendApi;
import com.example.myapplication.model.Order;
import com.example.myapplication.model.Product;

import java.util.ArrayList;
import java.util.List;

public class OrderDetailScreen {
    private final Activity activity;
    private final Navigator navigator;
    private final Order order;
    private final BackendApi backendApi;
    private final Runnable onBack;
    private LinearLayout historySection;
    private LinearLayout statusRow;
    private LinearLayout statusCard;
    private LinearLayout progressIndicator;
    private LinearLayout actionRow;
    private TextView updateStatusButton;
    private TextView cancelOrderButton;
    private TextView orderTitle;
    private TextView orderMeta;
    private TextView customerMeta;
    private String currentStatus;
    private final List<ImageView> productImages = new ArrayList<>();
    private final List<String> productNames = new ArrayList<>();

    public OrderDetailScreen(Activity activity, Navigator navigator, Order order, BackendApi backendApi) {
        this(activity, navigator, order, backendApi, navigator::showOrders);
    }

    public OrderDetailScreen(Activity activity, Navigator navigator, Order order,
                             BackendApi backendApi, Runnable onBack) {
        this.activity = activity;
        this.navigator = navigator;
        this.order = order;
        this.backendApi = backendApi;
        this.onBack = onBack == null ? navigator::showOrders : onBack;
        this.currentStatus = order.status;
    }

    public void show() {
        showModern();
    }

    private void showModern() {
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        OrderUi.applyBackground(scroll);
        LinearLayout root = OrderUi.column(activity);
        root.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 18),
                OrderUi.dp(activity, 20), OrderUi.dp(activity, 28));
        scroll.addView(root);

        LinearLayout header = OrderUi.row(activity);
        TextView back = OrderUi.text(activity, "‹", 32, OrderUi.INK, false);
        back.setGravity(Gravity.CENTER);
        back.setBackground(OrderUi.shape(Color.WHITE, OrderUi.dp(activity, 16)));
        header.addView(back, OrderUi.params(OrderUi.dp(activity, 46), OrderUi.dp(activity, 46)));
        back.setOnClickListener(v -> onBack.run());
        TextView title = OrderUi.text(activity, "Chi tiết đơn", 25, OrderUi.INK, true);
        LinearLayout.LayoutParams titleParams = OrderUi.params(0, -2);
        titleParams.leftMargin = OrderUi.dp(activity, 14);
        titleParams.weight = 1;
        header.addView(title, titleParams);
        root.addView(header);
        header.setPadding(OrderUi.dp(activity, 6), OrderUi.dp(activity, 4),
                OrderUi.dp(activity, 12), OrderUi.dp(activity, 4));
        title.setText("Chi tiết đơn");
        title.setTextColor(OrderUi.INK);

        statusCard = OrderUi.card(activity);
        LinearLayout.LayoutParams statusCardParams = OrderUi.params(-1, -2);
        statusCardParams.topMargin = OrderUi.dp(activity, 16);
        root.addView(statusCard, statusCardParams);
        statusCard.setPadding(OrderUi.dp(activity, 16), OrderUi.dp(activity, 14),
                OrderUi.dp(activity, 16), OrderUi.dp(activity, 14));
        statusRow = OrderUi.row(activity);
        LinearLayout info = OrderUi.column(activity);
        orderTitle = OrderUi.text(activity, "", 18, OrderUi.INK, true);
        info.addView(orderTitle);
        orderMeta = OrderUi.text(activity, "", 14, OrderUi.MUTED, false);
        LinearLayout.LayoutParams metaParams = OrderUi.params(-2, -2);
        metaParams.topMargin = OrderUi.dp(activity, 4);
        info.addView(orderMeta, metaParams);
        customerMeta = OrderUi.text(activity, "", 13, OrderUi.MUTED, false);
        LinearLayout.LayoutParams customerMetaParams = OrderUi.params(-2, -2);
        customerMetaParams.topMargin = OrderUi.dp(activity, 3);
        info.addView(customerMeta, customerMetaParams);
        LinearLayout.LayoutParams infoParams = OrderUi.params(0, -2);
        infoParams.weight = 1;
        statusRow.addView(info, infoParams);
        statusCard.addView(statusRow);
        renderModernStatusRow();

        LinearLayout deliveryCard = buildOrderMetaCard();
        if (deliveryCard != null) {
            LinearLayout.LayoutParams deliveryParams = OrderUi.params(-1, -2);
            deliveryParams.topMargin = OrderUi.dp(activity, 12);
            root.addView(deliveryCard, deliveryParams);
        }

        LinearLayout itemsCard = OrderUi.card(activity);
        LinearLayout.LayoutParams itemsCardParams = OrderUi.params(-1, -2);
        itemsCardParams.topMargin = OrderUi.dp(activity, 12);
        root.addView(itemsCard, itemsCardParams);
        itemsCard.addView(OrderUi.text(activity, "Danh sách món", 17, OrderUi.INK, true));
        for (int i = 0; i < order.items.size(); i++) {
            Order.Item item = order.items.get(i);
            if (i > 0) ViewDivider.add(itemsCard, activity);
            LinearLayout itemRow = OrderUi.row(activity);
            ImageView image = new ImageView(activity);
            image.setBackgroundResource(com.example.myapplication.R.drawable.product_placeholder);
            image.setClipToOutline(true);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            productImages.add(image);
            productNames.add(item.name);
            itemRow.addView(image, OrderUi.params(OrderUi.dp(activity, 60), OrderUi.dp(activity, 60)));

            LinearLayout itemInfo = OrderUi.column(activity);
            itemInfo.addView(OrderUi.text(activity, item.name, 15, OrderUi.INK, true));
            TextView unitPrice = OrderUi.text(activity, OrderUi.money(item.unitPrice), 13, OrderUi.MUTED, false);
            LinearLayout.LayoutParams unitPriceParams = OrderUi.params(-2, -2);
            unitPriceParams.topMargin = OrderUi.dp(activity, 4);
            itemInfo.addView(unitPrice, unitPriceParams);
            LinearLayout.LayoutParams infoLayoutParams = OrderUi.params(0, -2);
            infoLayoutParams.weight = 1;
            infoLayoutParams.leftMargin = OrderUi.dp(activity, 12);
            itemRow.addView(itemInfo, infoLayoutParams);

            LinearLayout qtyAndTotal = OrderUi.column(activity);
            qtyAndTotal.setGravity(Gravity.END);
            qtyAndTotal.addView(OrderUi.text(activity, "x" + item.quantity, 14, OrderUi.INK, false));
            TextView lineTotal = OrderUi.text(activity,
                    OrderUi.money(item.quantity * item.unitPrice), 14, OrderUi.INK, true);
            LinearLayout.LayoutParams lineTotalParams = OrderUi.params(-2, -2);
            lineTotalParams.topMargin = OrderUi.dp(activity, 4);
            qtyAndTotal.addView(lineTotal, lineTotalParams);
            itemRow.addView(qtyAndTotal);
            LinearLayout.LayoutParams itemRowParams = OrderUi.params(-1, -2);
            itemRowParams.topMargin = OrderUi.dp(activity, 12);
            itemsCard.addView(itemRow, itemRowParams);
        }

        ViewDivider.add(itemsCard, activity);
        LinearLayout totalRow = OrderUi.row(activity);
        TextView totalLabel = OrderUi.text(activity, "Tổng tiền", 17, OrderUi.COFFEE, true);
        LinearLayout.LayoutParams totalLabelParams = OrderUi.params(0, -2);
        totalLabelParams.weight = 1;
        totalRow.addView(totalLabel, totalLabelParams);
        totalRow.addView(OrderUi.text(activity, OrderUi.money(order.getTotal()), 20,
                OrderUi.COFFEE, true));
        itemsCard.addView(totalRow);

        if (hasNextStatus()) {
            actionRow = OrderUi.row(activity);
            LinearLayout.LayoutParams actionRowParams = OrderUi.params(-1, -2);
            actionRowParams.topMargin = OrderUi.dp(activity, 18);
            root.addView(actionRow, actionRowParams);

            cancelOrderButton = OrderUi.text(activity, "Hủy đơn", 15,
                    Color.rgb(160, 54, 48), true);
            cancelOrderButton.setGravity(Gravity.CENTER);
            cancelOrderButton.setPadding(0, OrderUi.dp(activity, 14), 0, OrderUi.dp(activity, 14));
            GradientDrawable cancelBackground = new GradientDrawable();
            cancelBackground.setColor(Color.rgb(252, 226, 224));
            cancelBackground.setCornerRadius(OrderUi.dp(activity, 16));
            cancelBackground.setStroke(OrderUi.dp(activity, 1), Color.rgb(245, 199, 195));
            cancelOrderButton.setBackground(cancelBackground);
            actionRow.addView(cancelOrderButton, new LinearLayout.LayoutParams(0, -2, 1f));
            cancelOrderButton.setOnClickListener(v ->
                    confirmStatusChange("CANCELLED"));

            updateStatusButton = OrderUi.text(activity, modernActionLabel(), 15, Color.WHITE, true);
            updateStatusButton.setGravity(Gravity.CENTER);
            updateStatusButton.setPadding(0, OrderUi.dp(activity, 14), 0, OrderUi.dp(activity, 14));
            updateStatusButton.setBackground(OrderUi.shape(OrderUi.COFFEE, OrderUi.dp(activity, 16)));
            LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(0, -2, 1.6f);
            actionParams.leftMargin = OrderUi.dp(activity, 10);
            actionRow.addView(updateStatusButton, actionParams);
            updateStatusButton.setOnClickListener(v -> {
                String nextStatus = currentStatus.equals(displayStatus("PENDING"))
                        ? "PREPARING" : "COMPLETED";
                confirmStatusChange(nextStatus);
            });
        }

        historySection = null;
        activity.setContentView(scroll);
        loadProductImages();
    }

    private String modernActionLabel() {
        return currentStatus.equals(displayStatus("PENDING"))
                ? "Xác nhận & pha chế" : "Hoàn tất đơn";
    }

    private void renderModernStatusRow() {
        if (orderTitle == null || orderMeta == null) return;
        orderTitle.setText("Đơn hàng " + order.id);
        orderMeta.setText(OrderUi.formatDateTime(order.dateTime));
        String customer = order.customer == null ? "" : order.customer.trim();
        String phone = order.phone == null ? "" : order.phone.trim();
        if (phone.isEmpty()) phone = "Chưa có số điện thoại";
        customerMeta.setText(customer.isEmpty() ? phone : customer + "  ·  " + phone);
        statusRow.removeViews(1, statusRow.getChildCount() - 1);
        statusRow.addView(OrderUi.badge(activity, currentStatus));
        renderProgressIndicator();
    }

    private LinearLayout buildOrderMetaCard() {
        String fulfillment = order.fulfillment == null ? "" : order.fulfillment.trim();
        String address = order.address == null ? "" : order.address.trim();
        String payment = order.payment == null ? "" : order.payment.trim();
        String note = order.note == null ? "" : order.note.trim();
        if (fulfillment.isEmpty() && address.isEmpty() && payment.isEmpty() && note.isEmpty()) {
            return null;
        }
        LinearLayout card = OrderUi.card(activity);
        card.addView(OrderUi.text(activity, "Thông tin đơn hàng", 16, OrderUi.INK, true));
        if (!fulfillment.isEmpty()) addMetaRow(card, "Hình thức", fulfillment);
        if (!address.isEmpty()) addMetaRow(card, "Địa chỉ", address);
        if (!payment.isEmpty()) addMetaRow(card, "Thanh toán", payment);
        if (!note.isEmpty()) {
            TextView noteBox = OrderUi.text(activity, "Ghi chú: " + note,
                    13, Color.rgb(143, 94, 0), true);
            noteBox.setPadding(OrderUi.dp(activity, 12), OrderUi.dp(activity, 9),
                    OrderUi.dp(activity, 12), OrderUi.dp(activity, 9));
            noteBox.setBackground(OrderUi.shape(Color.rgb(255, 246, 224), OrderUi.dp(activity, 12)));
            LinearLayout.LayoutParams noteParams = OrderUi.params(-1, -2);
            noteParams.topMargin = OrderUi.dp(activity, 10);
            card.addView(noteBox, noteParams);
        }
        return card;
    }

    private void addMetaRow(LinearLayout parent, String label, String value) {
        LinearLayout row = OrderUi.row(activity);
        LinearLayout.LayoutParams params = OrderUi.params(-1, -2);
        params.topMargin = OrderUi.dp(activity, 8);
        parent.addView(row, params);
        row.addView(OrderUi.text(activity, label, 13, OrderUi.MUTED, false),
                new LinearLayout.LayoutParams(OrderUi.dp(activity, 96), -2));
        TextView val = OrderUi.text(activity, value, 13, OrderUi.INK, true);
        row.addView(val, new LinearLayout.LayoutParams(0, -2, 1f));
    }

    private void loadProductImages() {
        backendApi.getProducts(new BackendApi.Callback<List<Product>>() {
            @Override public void onSuccess(List<Product> products) {
                if (products == null) return;
                for (int i = 0; i < productNames.size(); i++) {
                    String imageUri = null;
                    for (Product product : products) {
                        if (product.name != null && product.name.equalsIgnoreCase(productNames.get(i))) {
                            imageUri = product.imageUri;
                            break;
                        }
                    }
                    ProductImageLoader.load(productImages.get(i), imageUri);
                }
            }
            @Override public void onError(BackendApi.ApiError error) { }
        });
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
        TextView date = OrderUi.text(activity, OrderUi.formatDateTime(order.dateTime), 13, OrderUi.INK, true);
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
                TextView dot = OrderUi.text(activity, i <= active ? "✓" : "•", 18, color, true);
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
                which -> confirmStatusChange(statuses[which]));
    }

    private void confirmStatusChange(String status) {
        boolean cancelling = "CANCELLED".equals(status);
        boolean completing = "COMPLETED".equals(status);
        String title = cancelling ? "Xác nhận hủy đơn" : "Xác nhận chuyển trạng thái";
        String confirmLabel = cancelling ? "Hủy đơn" : "Xác nhận";
        androidx.appcompat.app.AlertDialog.Builder builder =
                new androidx.appcompat.app.AlertDialog.Builder(activity).setTitle(title);
        if (completing) builder.setMessage("Xác nhận hoàn thành đơn");
        androidx.appcompat.app.AlertDialog dialog = builder
                .setNegativeButton(cancelling ? "Quay lại" : "Hủy", null)
                .setPositiveButton(confirmLabel, null)
                .create();
        dialog.setOnShowListener(ignored -> {
            android.widget.Button negative = dialog.getButton(
                    androidx.appcompat.app.AlertDialog.BUTTON_NEGATIVE);
            android.widget.Button positive = dialog.getButton(
                    androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE);
            int actionColor = cancelling ? Color.rgb(160, 54, 48) : OrderUi.COFFEE;
            negative.setText(cancelling ? "Quay lại" : "Hủy");
            negative.setTextColor(OrderUi.MUTED);
            negative.setAllCaps(false);
            positive.setTextColor(Color.WHITE);
            positive.setAllCaps(false);
            positive.setBackground(OrderUi.shape(actionColor, OrderUi.dp(activity, 12)));
            positive.setBackgroundTintList(ColorStateList.valueOf(actionColor));
            positive.setMinHeight(OrderUi.dp(activity, 42));
            positive.setPadding(OrderUi.dp(activity, 16), OrderUi.dp(activity, 8),
                    OrderUi.dp(activity, 16), OrderUi.dp(activity, 8));
            AdminDialogs.applyRoundedWindow(activity, dialog);
            positive.setOnClickListener(button -> {
                dialog.dismiss();
                updateStatus(status);
            });
        });
        dialog.show();
    }

    private void updateStatus(String status) {
        if (updateStatusButton != null) updateStatusButton.setEnabled(false);
        if (cancelOrderButton != null) cancelOrderButton.setEnabled(false);
        backendApi.updateOrderStatus(orderId(), status, new BackendApi.Callback<String>() {
            @Override public void onSuccess(String result) {
                currentStatus = displayStatus(result);
                renderModernStatusRow();
                if (!hasNextStatus()) {
                    if (actionRow != null && actionRow.getParent() instanceof ViewGroup) {
                        ((ViewGroup) actionRow.getParent()).removeView(actionRow);
                    }
                    actionRow = null;
                    updateStatusButton = null;
                    cancelOrderButton = null;
                } else if (updateStatusButton != null) {
                    updateStatusButton.setText(modernActionLabel());
                    updateStatusButton.setEnabled(true);
                    if (cancelOrderButton != null) cancelOrderButton.setEnabled(true);
                }
                Toast.makeText(activity, "Đơn đã chuyển sang " + currentStatus + ".", Toast.LENGTH_SHORT).show();
                if (historySection != null) loadHistory();
            }
            @Override public void onError(BackendApi.ApiError error) {
                if (updateStatusButton != null) updateStatusButton.setEnabled(true);
                if (cancelOrderButton != null) cancelOrderButton.setEnabled(true);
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
                    LinearLayout row = OrderUi.column(activity);
                    row.setPadding(OrderUi.dp(activity, 12), OrderUi.dp(activity, 11), OrderUi.dp(activity, 12), OrderUi.dp(activity, 11));
                    row.setBackground(OrderUi.shape(Color.rgb(250, 248, 245), OrderUi.dp(activity, 12)));
                    String transition = entry;
                    String details = "";
                    int detailsStart = entry.indexOf(" · Người thực hiện: ");
                    if (detailsStart >= 0) {
                        transition = entry.substring(0, detailsStart);
                        details = entry.substring(detailsStart + 3);
                    }
                    row.addView(OrderUi.text(activity, transition, 13, OrderUi.INK, true));
                    if (!details.isEmpty()) {
                        details = details.replace(" · ", "\n");
                        int timeStart = details.indexOf("\n");
                        if (timeStart >= 0) {
                            String timestamp = details.substring(timeStart + 1).replace('T', ' ');
                            int fraction = timestamp.indexOf('.');
                            if (fraction >= 0) timestamp = timestamp.substring(0, fraction);
                            details = details.substring(0, timeStart) + "\n" + timestamp;
                        }
                        TextView metadata = OrderUi.text(activity, details, 11, OrderUi.MUTED, false);
                        LinearLayout.LayoutParams metadataParams = OrderUi.params(-1, -2);
                        metadataParams.topMargin = OrderUi.dp(activity, 5);
                        row.addView(metadata, metadataParams);
                    }
                    LinearLayout.LayoutParams params = OrderUi.params(-1, -2);
                    params.topMargin = OrderUi.dp(activity, 8);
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
