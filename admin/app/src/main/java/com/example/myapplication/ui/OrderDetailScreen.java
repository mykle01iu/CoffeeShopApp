package com.example.myapplication.ui;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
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
    private Order order;
    private final BackendApi backendApi;
    private final Runnable onBack;
    private LinearLayout statusRow;
    private LinearLayout statusCard;
    private LinearLayout progressIndicator;
    private LinearLayout actionRow;
    private LinearLayout bottomActions;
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
        backendApi.getAdminOrder(order.backendId, new BackendApi.Callback<Order>() {
            @Override public void onSuccess(Order result) {
                order = result;
                currentStatus = result.status;
                showModern();
            }
            @Override public void onError(BackendApi.ApiError error) {
                Toast.makeText(activity, "Không tải được chi tiết đơn: " + error.message, Toast.LENGTH_LONG).show();
                showModern();
            }
        });
    }

    private void showModern() {
        LinearLayout screen = OrderUi.column(activity);
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        OrderUi.applyBackground(scroll);
        LinearLayout root = OrderUi.column(activity);
        root.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 18),
                OrderUi.dp(activity, 20), OrderUi.dp(activity, 18));
        scroll.addView(root);
        bottomActions = OrderUi.column(activity);
        bottomActions.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 10),
                OrderUi.dp(activity, 20), OrderUi.dp(activity, 14));
        bottomActions.setBackgroundColor(Color.WHITE);
        bottomActions.setElevation(OrderUi.dp(activity, 8));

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
        itemsCard.addView(OrderUi.text(activity, "Danh sách món (" + order.items.size() + ")", 17, OrderUi.INK, true));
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
            String sizeLine = (item.size.isEmpty() ? "" : "Size " + item.size + "  ·  ") + OrderUi.money(item.unitPrice);
            TextView unitPrice = OrderUi.text(activity, sizeLine, 13, OrderUi.MUTED, false);
            LinearLayout.LayoutParams unitPriceParams = OrderUi.params(-2, -2);
            unitPriceParams.topMargin = OrderUi.dp(activity, 4);
            itemInfo.addView(unitPrice, unitPriceParams);
            for (String topping : item.toppings) {
                TextView toppingView = OrderUi.text(activity, topping, 13, OrderUi.MUTED, false);
                LinearLayout.LayoutParams toppingParams = OrderUi.params(-1, -2);
                toppingParams.topMargin = OrderUi.dp(activity, 3);
                itemInfo.addView(toppingView, toppingParams);
            }
            StringBuilder options = new StringBuilder();
            if (item.sugarLevel > 0) appendOption(options, "Đường " + item.sugarLevel + "%");
            if (!item.iceLevel.isEmpty()) appendOption(options, "Đá " + item.iceLevel);
            if (!item.temperature.isEmpty()) appendOption(options, item.temperature);
            if (item.warmUp) appendOption(options, "Làm nóng");
            if (!item.note.isEmpty()) appendOption(options, "Ghi chú: " + item.note);
            if (options.length() > 0) {
                TextView optionsView = OrderUi.text(activity, options.toString(), 12, OrderUi.MUTED, false);
                LinearLayout.LayoutParams optionParams = OrderUi.params(-1, -2);
                optionParams.topMargin = OrderUi.dp(activity, 3);
                itemInfo.addView(optionsView, optionParams);
            }
            LinearLayout.LayoutParams infoLayoutParams = OrderUi.params(0, -2);
            infoLayoutParams.weight = 1;
            infoLayoutParams.leftMargin = OrderUi.dp(activity, 12);
            itemRow.addView(itemInfo, infoLayoutParams);

            LinearLayout qtyAndTotal = OrderUi.column(activity);
            qtyAndTotal.setGravity(Gravity.END);
            qtyAndTotal.addView(OrderUi.text(activity, "x" + item.quantity, 14, OrderUi.INK, false));
            TextView lineTotal = OrderUi.text(activity,
                    OrderUi.money(item.lineTotal), 14, OrderUi.INK, true);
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
            bottomActions.addView(actionRow, actionRowParams);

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
                String nextStatus = nextBackendStatus();
                if (nextStatus != null) confirmStatusChange(nextStatus);
            });
        }

        addPaymentActions(bottomActions);
        screen.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        if (bottomActions.getChildCount() > 0) {
            android.view.View divider = new android.view.View(activity);
            divider.setBackgroundColor(Color.rgb(235, 229, 222));
            bottomActions.addView(divider, 0, OrderUi.params(-1, OrderUi.dp(activity, 1)));
            screen.addView(bottomActions, OrderUi.params(-1, -2));
        }
        activity.setContentView(screen);
        loadProductImages();
    }

    private void addPaymentActions(LinearLayout root) {
        String state = order.paymentStatus.toUpperCase(java.util.Locale.ROOT);
        boolean confirmableMethod = "COD".equalsIgnoreCase(order.payment)
                || "CASH".equalsIgnoreCase(order.payment) || "VIETQR".equalsIgnoreCase(order.payment);
        if (!("PAID".equals(state) || "UNPAID".equals(state) && confirmableMethod)) return;
        LinearLayout actions = OrderUi.row(activity);
        LinearLayout.LayoutParams params = OrderUi.params(-1, -2);
        params.topMargin = OrderUi.dp(activity, 12);
        root.addView(actions, params);
        if ("UNPAID".equals(state)) {
            TextView confirm = OrderUi.text(activity, "Xác nhận đã thanh toán", 14, Color.WHITE, true);
            confirm.setGravity(Gravity.CENTER);
            confirm.setPadding(OrderUi.dp(activity, 10), OrderUi.dp(activity, 12),
                    OrderUi.dp(activity, 10), OrderUi.dp(activity, 12));
            confirm.setBackground(OrderUi.shape(OrderUi.COFFEE, OrderUi.dp(activity, 12)));
            actions.addView(confirm, OrderUi.params(-1, -2));
            confirm.setOnClickListener(v -> confirmPayment());
        } else {
            TextView refund = OrderUi.text(activity, "Hoàn tiền", 14, Color.rgb(160, 54, 48), true);
            refund.setGravity(Gravity.CENTER);
            refund.setPadding(OrderUi.dp(activity, 10), OrderUi.dp(activity, 12),
                    OrderUi.dp(activity, 10), OrderUi.dp(activity, 12));
            refund.setBackground(OrderUi.shape(Color.rgb(252, 226, 224), OrderUi.dp(activity, 12)));
            actions.addView(refund, OrderUi.params(-1, -2));
            refund.setOnClickListener(v -> refundPayment());
        }
    }

    private void confirmPayment() {
        android.widget.EditText reference = new android.widget.EditText(activity);
        reference.setHint("Mã tham chiếu (không bắt buộc)");
        reference.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(100)});
        android.widget.EditText note = new android.widget.EditText(activity);
        note.setHint("Ghi chú (không bắt buộc)");
        note.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(500)});
        LinearLayout form = OrderUi.column(activity);
        form.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 4), OrderUi.dp(activity, 20), 0);
        form.addView(reference);
        form.addView(note);
        new androidx.appcompat.app.AlertDialog.Builder(activity).setTitle("Xác nhận thanh toán")
                .setView(form).setNegativeButton("Đóng", null).setPositiveButton("Xác nhận", (d, w) ->
                        backendApi.confirmOrderPayment(orderId(), reference.getText().toString(), note.getText().toString(),
                                new BackendApi.Callback<Order>() {
                                    @Override public void onSuccess(Order updated) {
                                        Toast.makeText(activity, "Đã xác nhận thanh toán.", Toast.LENGTH_SHORT).show();
                                        navigator.showOrderDetail(updated);
                                    }
                                    @Override public void onError(BackendApi.ApiError error) {
                                        Toast.makeText(activity, "Không xác nhận được: " + error.message, Toast.LENGTH_LONG).show();
                                    }
                                })).show();
    }

    private void refundPayment() {
        android.widget.EditText reason = new android.widget.EditText(activity);
        reason.setHint("Lý do hoàn tiền");
        reason.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(500)});
        new androidx.appcompat.app.AlertDialog.Builder(activity).setTitle("Hoàn tiền đơn hàng")
                .setView(reason).setNegativeButton("Đóng", null).setPositiveButton("Hoàn tiền", (d, w) -> {
                    String value = reason.getText().toString().trim();
                    if (value.isEmpty()) {
                        Toast.makeText(activity, "Vui lòng nhập lý do hoàn tiền.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    backendApi.refundOrder(orderId(), value, null, java.util.UUID.randomUUID().toString(),
                            new BackendApi.Callback<Order>() {
                                @Override public void onSuccess(Order updated) {
                                    Toast.makeText(activity, "Đã gửi yêu cầu hoàn tiền.", Toast.LENGTH_SHORT).show();
                                    navigator.showOrderDetail(updated);
                                }
                                @Override public void onError(BackendApi.ApiError error) {
                                    Toast.makeText(activity, "Không hoàn tiền được: " + error.message, Toast.LENGTH_LONG).show();
                                }
                            });
                }).show();
    }

    private String modernActionLabel() {
        String next = nextBackendStatus();
        if ("CONFIRMED".equals(next)) return "Xác nhận đơn";
        if ("PREPARING".equals(next)) return "Bắt đầu pha chế";
        if ("DELIVERING".equals(next)) return "Bắt đầu giao hàng";
        if ("READY".equals(next)) return "Sẵn sàng nhận";
        return "Hoàn tất đơn";
    }

    private String nextBackendStatus() {
        if (currentStatus.equals(displayStatus("PENDING"))) {
            return order.fulfillment != null && !order.fulfillment.trim().isEmpty()
                    ? "CONFIRMED" : "PREPARING";
        }
        if (currentStatus.equals(displayStatus("CONFIRMED"))) return "PREPARING";
        if (currentStatus.equals(displayStatus("PREPARING"))) {
            if (order.fulfillment == null || order.fulfillment.trim().isEmpty()) return "COMPLETED";
            return isDeliveryOrder() ? "DELIVERING" : "READY";
        }
        if (currentStatus.equals(displayStatus("DELIVERING"))
                || currentStatus.equals(displayStatus("READY"))) return "COMPLETED";
        return null;
    }

    private boolean isDeliveryOrder() {
        return order.fulfillment != null && "DELIVERY".equalsIgnoreCase(order.fulfillment.trim());
    }

    private void renderModernStatusRow() {
        if (orderTitle == null || orderMeta == null) return;
        orderTitle.setText("Đơn hàng " + order.getDisplayCode());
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
        String fulfillment = order.fulfillment.trim();
        String address = order.shipAddress.trim();
        String payment = order.payment.trim();
        String note = order.note.trim();
        LinearLayout card = OrderUi.card(activity);
        card.addView(OrderUi.text(activity, "Thông tin đơn hàng", 16, OrderUi.INK, true));
        addMetaRow(card, "Mã đơn", order.getDisplayCode());
        if (!fulfillment.isEmpty()) addHighlightedMetaRow(card, "Hình thức", displayFulfillment(fulfillment),
                Color.rgb(124, 79, 43), Color.rgb(249, 239, 225));
        if (!order.shipName.isEmpty()) addMetaRow(card, "Người nhận", order.shipName);
        if (!order.shipPhone.isEmpty()) addMetaRow(card, "SĐT nhận", order.shipPhone);
        if (!address.isEmpty()) addMetaRow(card, "Địa chỉ", address);
        if (!order.storeName.isEmpty()) addMetaRow(card, "Cửa hàng", order.storeName);
        if (!order.tableNo.isEmpty()) addMetaRow(card, "Bàn", order.tableNo);
        if (!payment.isEmpty()) addHighlightedMetaRow(card, "Thanh toán", displayPaymentMethod(payment),
                Color.rgb(105, 78, 51), Color.rgb(247, 243, 236));
        if (!order.paymentStatus.isEmpty()) {
            boolean unpaid = "UNPAID".equalsIgnoreCase(order.paymentStatus);
            boolean refunded = "REFUNDED".equalsIgnoreCase(order.paymentStatus);
            addHighlightedMetaRow(card, "Trạng thái TT", displayPaymentStatus(order.paymentStatus),
                    refunded ? Color.rgb(160, 54, 48) : unpaid ? Color.rgb(143, 94, 0) : Color.rgb(39, 112, 65),
                    refunded ? Color.rgb(252, 226, 224) : unpaid ? Color.rgb(255, 243, 218) : Color.rgb(226, 244, 231));
        }
        if (!order.paymentReference.isEmpty()) addMetaRow(card, "Mã giao dịch", order.paymentReference);
        if (!order.paymentConfirmedAt.isEmpty()) addMetaRow(card, "Đã thu lúc", OrderUi.formatDateTime(order.paymentConfirmedAt));
        if (!order.paymentNote.isEmpty()) addMetaRow(card, "Ghi chú thanh toán", order.paymentNote);
        addMetaRow(card, "Tạm tính", OrderUi.money(order.getSubtotal()));
        addMetaRow(card, "Phí giao hàng", OrderUi.money(order.shippingFee));
        addMetaRow(card, "Giảm giá", OrderUi.money(order.discountAmount + order.tierDiscount));
        if (!order.shipNote.isEmpty()) addMetaRow(card, "Ghi chú giao", order.shipNote);
        if (!order.cancelReason.isEmpty()) addMetaRow(card, "Lý do hủy", order.cancelReason);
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

    private void addHighlightedMetaRow(LinearLayout parent, String label, String value, int foreground, int background) {
        LinearLayout row = OrderUi.row(activity);
        LinearLayout.LayoutParams params = OrderUi.params(-1, -2);
        params.topMargin = OrderUi.dp(activity, 9);
        parent.addView(row, params);
        row.addView(OrderUi.text(activity, label, 13, OrderUi.MUTED, false),
                new LinearLayout.LayoutParams(OrderUi.dp(activity, 96), -2));
        TextView pill = OrderUi.text(activity, value, 12, foreground, true);
        pill.setMaxWidth(OrderUi.dp(activity, 220));
        pill.setPadding(OrderUi.dp(activity, 10), OrderUi.dp(activity, 7),
                OrderUi.dp(activity, 10), OrderUi.dp(activity, 7));
        pill.setBackground(OrderUi.shape(background, OrderUi.dp(activity, 10)));
        row.addView(pill, OrderUi.params(-2, -2));
    }

    private String displayFulfillment(String value) {
        if ("DELIVERY".equalsIgnoreCase(value)) return "Giao hàng (DELIVERY)";
        if ("PICKUP".equalsIgnoreCase(value)) return "Đến lấy (PICKUP)";
        if ("DINE_IN".equalsIgnoreCase(value)) return "Dùng tại quán (DINE_IN)";
        return value;
    }

    private String displayPaymentMethod(String value) {
        if ("COD".equalsIgnoreCase(value)) return "COD";
        if ("VIETQR".equalsIgnoreCase(value)) return "VietQR";
        if ("CASH".equalsIgnoreCase(value)) return "Tiền mặt";
        return value;
    }

    private String displayPaymentStatus(String value) {
        if ("UNPAID".equalsIgnoreCase(value)) return "CHƯA THANH TOÁN (UNPAID)";
        if ("PAID".equalsIgnoreCase(value)) return "ĐÃ THANH TOÁN (PAID)";
        if ("REFUNDED".equalsIgnoreCase(value)) return "ĐÃ HOÀN TIỀN (REFUNDED)";
        return value;
    }

    private void appendOption(StringBuilder options, String value) {
        if (options.length() > 0) options.append(" · ");
        options.append(value);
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
        return order.backendId;
    }

    private boolean hasNextStatus() {
        return nextBackendStatus() != null;
    }

    private String nextActionLabel() {
        return modernActionLabel();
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
            String[] labels = order.fulfillment.isEmpty()
                    ? new String[]{"Chờ xác nhận", "Đang chuẩn bị", "Hoàn thành"}
                    : isDeliveryOrder()
                    ? new String[]{"Chờ xác nhận", "Đã xác nhận", "Đang chuẩn bị", "Đang giao", "Hoàn thành"}
                    : new String[]{"Chờ xác nhận", "Đã xác nhận", "Đang chuẩn bị", "Sẵn sàng nhận", "Hoàn thành"};
            int active;
            if ("Chờ xác nhận".equals(currentStatus)) active = 0;
            else if ("Đã xác nhận".equals(currentStatus)) active = 1;
            else if ("Đang chuẩn bị".equals(currentStatus)) active = order.fulfillment.isEmpty() ? 1 : 2;
            else if ("Đang giao".equals(currentStatus) || "Sẵn sàng nhận".equals(currentStatus)) active = 3;
            else active = labels.length - 1;
            android.widget.FrameLayout track = new android.widget.FrameLayout(activity);
            LinearLayout.LayoutParams trackParams = OrderUi.params(-1, -2);
            trackParams.topMargin = OrderUi.dp(activity, 2);
            LinearLayout row = OrderUi.row(activity);
            for (int i = 0; i < labels.length; i++) {
                boolean done = i < active || ("Hoàn thành".equals(currentStatus) && i == active);
                boolean selected = i == active;
                LinearLayout step = OrderUi.column(activity);
                step.setGravity(Gravity.CENTER);
                int nodeSize = OrderUi.dp(activity, 32);
                StatusIconView dot = new StatusIconView(activity, i, selected, done, isDeliveryOrder());
                LinearLayout.LayoutParams nodeParams = OrderUi.params(nodeSize, nodeSize);
                step.addView(dot, nodeParams);
                int labelColor = done ? Color.rgb(47, 132, 82)
                        : selected ? Color.rgb(125, 78, 38) : Color.rgb(157, 155, 151);
                TextView text = OrderUi.text(activity, labels[i], 10, labelColor, selected || done);
                text.setGravity(Gravity.CENTER);
                text.setMaxLines(2);
                text.setPadding(OrderUi.dp(activity, 2), OrderUi.dp(activity, 5),
                        OrderUi.dp(activity, 2), 0);
                step.addView(text);
                LinearLayout.LayoutParams stepParams = OrderUi.params(0, -2);
                stepParams.weight = 1;
                row.addView(step, stepParams);
            }
            android.widget.FrameLayout.LayoutParams rowParams = new android.widget.FrameLayout.LayoutParams(-1, -2);
            rowParams.gravity = Gravity.TOP;
            track.addView(new StepConnectorView(activity, labels.length, active),
                    new android.widget.FrameLayout.LayoutParams(-1, OrderUi.dp(activity, 32)));
            track.addView(row, rowParams);
            progressIndicator.addView(track, trackParams);
        }
        statusCard.addView(progressIndicator, 1, params);
    }

    private void showStatusChoices() {
        final String[] statuses;
        final String[] labels;
        if ("Chờ xác nhận".equals(currentStatus)) {
            String first = nextBackendStatus();
            statuses = new String[]{first, "CANCELLED"};
            labels = new String[]{displayStatus(first), "Đã hủy"};
        } else if ("Đã xác nhận".equals(currentStatus) || "Đang chuẩn bị".equals(currentStatus)) {
            String first = nextBackendStatus();
            statuses = new String[]{first, "CANCELLED"};
            labels = new String[]{displayStatus(first), "Đã hủy"};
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
        android.widget.EditText reasonInput = null;
        if (cancelling) {
            reasonInput = new android.widget.EditText(activity);
            reasonInput.setHint("Nhập lý do hủy đơn");
            reasonInput.setSingleLine(false);
            reasonInput.setMaxLines(3);
            reasonInput.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(500)});
            int pad = OrderUi.dp(activity, 20);
            reasonInput.setPadding(pad, pad / 2, pad, pad / 2);
            builder.setView(reasonInput);
        } else if (completing) builder.setMessage("Xác nhận hoàn thành đơn");
        final android.widget.EditText cancellationReason = reasonInput;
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
                String reason = cancellationReason == null ? null : cancellationReason.getText().toString().trim();
                if (cancelling && reason.isEmpty()) {
                    Toast.makeText(activity, "Vui lòng nhập lý do hủy đơn.", Toast.LENGTH_SHORT).show();
                    return;
                }
                updateStatus(status, reason);
            });
        });
        dialog.show();
    }

    private void updateStatus(String status) { updateStatus(status, null); }

    private void updateStatus(String status, String reason) {
        if (updateStatusButton != null) updateStatusButton.setEnabled(false);
        if (cancelOrderButton != null) cancelOrderButton.setEnabled(false);
        backendApi.updateOrderStatus(orderId(), status, reason, new BackendApi.Callback<String>() {
            @Override public void onSuccess(String result) {
                currentStatus = displayStatus(result);
                order = new Order(order.backendId, order.id, order.customer, order.customerEmail, order.phone,
                        order.dateTime, currentStatus, order.fulfillment, order.shipAddress, order.payment,
                        order.note, order.subtotal, order.shippingFee, order.discountAmount, order.tierDiscount,
                        order.totalAmount, order.orderCode, order.shipName, order.shipPhone, order.shipNote,
                        order.storeName, order.tableNo, order.paymentStatus, order.paymentReference, order.paymentNote,
                        "CANCELLED".equals(result) ? reason : order.cancelReason, order.updatedAt,
                        order.paymentConfirmedAt, order.paymentConfirmedBy, order.items.toArray(new Order.Item[0]));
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
            case "CONFIRMED": return "Đã xác nhận";
            case "PREPARING": return "Đang chuẩn bị";
            case "DELIVERING": return "Đang giao";
            case "READY": return "Sẵn sàng nhận";
            case "COMPLETED": return "Hoàn thành";
            case "CANCELLED": return "Đã hủy";
            default: return status;
        }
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

    private static final class StepConnectorView extends android.view.View {
        private final int stepCount;
        private final int activeStep;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        StepConnectorView(Activity activity, int stepCount, int activeStep) {
            super(activity);
            this.stepCount = stepCount;
            this.activeStep = activeStep;
            paint.setStrokeWidth(1.5f * activity.getResources().getDisplayMetrics().density);
            paint.setStrokeCap(Paint.Cap.ROUND);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (stepCount < 2) return;
            float centerY = getHeight() / 2f;
            float radius = OrderUi.dp(getContext(), 13);
            for (int i = 0; i < stepCount - 1; i++) {
                float start = getWidth() * (i + 0.5f) / stepCount + radius + OrderUi.dp(getContext(), 2);
                float end = getWidth() * (i + 1.5f) / stepCount - radius - OrderUi.dp(getContext(), 2);
                paint.setColor(i < activeStep ? Color.rgb(47, 132, 82)
                        : i == activeStep ? Color.rgb(155, 110, 66) : Color.rgb(218, 216, 212));
                canvas.drawLine(start, centerY, end, centerY, paint);
            }
        }
    }

    private static final class StatusIconView extends android.view.View {
        private final int step;
        private final boolean active;
        private final boolean done;
        private final boolean delivery;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        StatusIconView(Activity activity, int step, boolean active, boolean done, boolean delivery) {
            super(activity);
            this.step = step;
            this.active = active;
            this.done = done;
            this.delivery = delivery;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float scale = Math.min(getWidth(), getHeight()) / 32f;
            paint.setStyle(Paint.Style.FILL);
            if (done) {
                paint.setColor(Color.rgb(47, 132, 82));
                canvas.drawCircle(cx, cy, 12.5f * scale, paint);
            } else if (active) {
                paint.setColor(Color.rgb(248, 239, 223));
                canvas.drawCircle(cx, cy, 15f * scale, paint);
                paint.setColor(Color.rgb(194, 151, 92));
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(1.2f * scale);
                canvas.drawCircle(cx, cy, 14f * scale, paint);
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.rgb(139, 91, 48));
                canvas.drawCircle(cx, cy, 11.5f * scale, paint);
            } else {
                paint.setColor(Color.rgb(239, 238, 235));
                canvas.drawCircle(cx, cy, 12.5f * scale, paint);
            }
            canvas.save();
            canvas.translate(cx - 9f * scale, cy - 9f * scale);
            canvas.scale(scale, scale);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(done || active ? Color.WHITE : Color.rgb(157, 155, 151));
            paint.setStrokeWidth(done ? 2.2f : active ? 1.9f : 1.6f);
            Path path = new Path();
            if (done) {
                drawCenteredCheck(canvas, paint);
                canvas.restore();
                return;
            }
            switch (step) {
                case 0: // pending, clock
                    canvas.drawCircle(9, 9, 5.6f, paint);
                    path.moveTo(9, 5.8f); path.lineTo(9, 9); path.lineTo(11.5f, 10.8f);
                    canvas.drawPath(path, paint);
                    break;
                case 1: // confirmed, check
                    drawCenteredCheck(canvas, paint);
                    break;
                case 2: // preparing, cup and steam
                    path.moveTo(4, 8); path.lineTo(12, 8); path.lineTo(11, 13); path.lineTo(5, 13); path.close();
                    canvas.drawPath(path, paint);
                    path.reset(); path.moveTo(12, 9); path.cubicTo(15, 8.5f, 15, 12, 11.5f, 11.8f);
                    canvas.drawPath(path, paint);
                    path.reset(); path.moveTo(6, 5.5f); path.cubicTo(4.5f, 4, 7.5f, 3.7f, 6.5f, 2);
                    canvas.drawPath(path, paint);
                    path.reset(); path.moveTo(10, 5.5f); path.cubicTo(8.5f, 4, 11.5f, 3.7f, 10.5f, 2);
                    canvas.drawPath(path, paint);
                    path.reset(); path.moveTo(4, 15); path.lineTo(13, 15); canvas.drawPath(path, paint);
                    break;
                case 3:
                    if (delivery) {
                        canvas.drawCircle(4, 13, 2, paint);
                        canvas.drawCircle(13.5f, 13, 2, paint);
                        path.moveTo(4, 13); path.lineTo(7, 8); path.lineTo(11, 8); path.lineTo(13.5f, 13);
                        path.lineTo(8, 13); path.lineTo(6.5f, 10); path.lineTo(4, 10);
                        canvas.drawPath(path, paint);
                        path.reset(); path.moveTo(8, 8); path.lineTo(6.5f, 6.5f); path.lineTo(4.5f, 6.5f);
                        canvas.drawPath(path, paint);
                    } else {
                        path.moveTo(4, 7); path.lineTo(14, 7); path.lineTo(13, 15); path.lineTo(5, 15); path.close();
                        canvas.drawPath(path, paint);
                        path.reset(); path.moveTo(6.5f, 7); path.cubicTo(6.5f, 2.5f, 11.5f, 2.5f, 11.5f, 7);
                        canvas.drawPath(path, paint);
                    }
                    break;
                default: // completed, outlined flag
                    path.moveTo(5, 15); path.lineTo(5, 3); path.lineTo(13.5f, 4.5f);
                    path.lineTo(11.7f, 8.5f); path.lineTo(13.5f, 11); path.lineTo(5, 9.5f);
                    canvas.drawPath(path, paint);
                    break;
            }
            canvas.restore();
        }

        private void drawCenteredCheck(Canvas canvas, Paint checkPaint) {
            Path check = new Path();
            check.moveTo(4.7f, 9f);
            check.lineTo(7.7f, 12f);
            check.lineTo(13.3f, 6f);
            canvas.drawPath(check, checkPaint);
        }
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
