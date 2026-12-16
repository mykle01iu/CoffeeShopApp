package com.coffeeshop.client.ui.home;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.OrderRepository;
import com.coffeeshop.client.data.OrderExtrasStore;
import com.coffeeshop.client.catalog.data.CatalogStore;
import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.model.OrderExtras;
import com.coffeeshop.client.model.OrderTotals;
import com.coffeeshop.client.model.OrderItemView;
import com.coffeeshop.client.model.CartItem;
import com.coffeeshop.client.model.Order;
import com.coffeeshop.client.model.OrderStatus;
import com.coffeeshop.client.model.PaymentMethod;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.SystemInsets;
import com.coffeeshop.client.model.OrderStatusUi;
import com.coffeeshop.client.ui.common.MoneyFormat;
import com.coffeeshop.client.ui.common.AuthExpiredHelper;
import com.coffeeshop.client.ui.common.StateView;
import com.coffeeshop.client.ui.common.UiGuard;
import com.coffeeshop.client.data.remote.dto.OrderStatusHistoryDto;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import java.text.NumberFormat;
import java.util.Locale;

public class OrderDetailActivity extends Activity {

    private String orderId;
    private TextView codeText, dateText, statusChip, addressText, paymentText;
    private TextView subtotalText, shippingText, discountLabel, discountText, totalText, pointsEarnedText;
    private LinearLayout itemsContainer;
    private Button btnCancelOrder, btnReorder;
    private boolean fetchingOrder;
    private boolean reordering;
    private StateView orderState;
    private static final int REQUEST_LOGIN = 803;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_detail);
        orderState = new StateView(findViewById(R.id.orderDetailState));
        SystemInsets.apply(this);
        FontUtils.applyInter(findViewById(android.R.id.content));

        orderId = getIntent().getStringExtra("orderId");

        ((TextView) findViewById(R.id.detailTitle)).setTypeface(FontUtils.lora(this, 600));

        findViewById(R.id.detailBack).setOnClickListener(v -> finish());

        codeText = findViewById(R.id.detailCodeText);
        dateText = findViewById(R.id.detailDateText);
        statusChip = findViewById(R.id.detailStatusChip);

        itemsContainer = findViewById(R.id.detailItemsContainer);

        addressText = findViewById(R.id.detailAddressText);
        paymentText = findViewById(R.id.detailPaymentText);

        subtotalText = findViewById(R.id.detailSubtotalText);
        shippingText = findViewById(R.id.detailShippingText);
        discountLabel = findViewById(R.id.detailDiscountLabel);
        discountText = findViewById(R.id.detailDiscountText);
        totalText = findViewById(R.id.detailTotalText);
        pointsEarnedText = findViewById(R.id.detailPointsEarnedText);

        btnCancelOrder = findViewById(R.id.btnCancelOrder);
        btnReorder = findViewById(R.id.btnReorder);

        btnCancelOrder.setVisibility(View.GONE); // TODO: Backend chưa có API huỷ đơn cho khách.

        loadOrderDetail();
    }

    @Override
    protected void onResume() {
        super.onResume();
        reordering = false;
        if (btnReorder != null) {
            btnReorder.setEnabled(true);
            btnReorder.setText(R.string.order_detail_reorder_button);
        }
        loadOrderDetail();
    }

    private void loadOrderDetail() {
        Order order = OrderRepository.getOrderById(orderId);
        if (order == null) {
            findViewById(R.id.orderDetailContent).setVisibility(View.GONE);
            orderState.showLoading();
            if (fetchingOrder) return;
            fetchingOrder = true;
            OrderRepository.fetchMyOrders(this, new OrderRepository.OrdersCallback() {
                @Override public void onSuccess(List<Order> orders) {
                    if (!UiGuard.isAlive(OrderDetailActivity.this)) return;
                    fetchingOrder = false;
                    if (OrderRepository.getOrderById(orderId) == null) {
                        Toast.makeText(OrderDetailActivity.this, R.string.orders_not_found, Toast.LENGTH_SHORT).show();
                        finish();
                    } else loadOrderDetail();
                }
                @Override public void onError(String message, boolean authExpired) { if (UiGuard.isAlive(OrderDetailActivity.this)) { fetchingOrder=false; if (authExpired) AuthExpiredHelper.handle(OrderDetailActivity.this, message, REQUEST_LOGIN); else orderState.showError(message, v -> loadOrderDetail()); } }
            });
            return;
        }

        orderState.showContent();
        findViewById(R.id.orderDetailContent).setVisibility(View.VISIBLE);

        codeText.setText(order.id);
        dateText.setText(order.createdAt);
        if (order.receiverName == null || order.receiverName.isEmpty()) addressText.setText(R.string.orders_missing_device_info);
        else addressText.setText(order.receiverName + " · " + order.phone + "\n" + order.address);

        String methodStr = getString(R.string.order_payment_cash);
        if (order.paymentMethod == PaymentMethod.WALLET) {
            methodStr = getString(R.string.order_payment_wallet);
        } else if (order.paymentMethod == PaymentMethod.CARD) {
            methodStr = getString(R.string.order_payment_card);
        }
        if (order.receiverName == null || order.receiverName.isEmpty()) {
            paymentText.setVisibility(View.GONE);
        } else {
            paymentText.setVisibility(View.VISIBLE);
            paymentText.setText(getString(R.string.order_payment_format, methodStr));
        }

        statusChip.setText(getString(OrderStatusUi.labelRes(order.status)));
        statusChip.setBackgroundColor(OrderStatusUi.background(this, order.status));
        statusChip.setTextColor(OrderStatusUi.foreground(this, order.status));

        itemsContainer.removeAllViews();
        NumberFormat fmt = NumberFormat.getIntegerInstance(new Locale("vi", "VN"));

        if (order.itemViews != null) {
            LayoutInflater inflater = LayoutInflater.from(this);
            for (OrderItemView item : order.itemViews) {
                View itemView = inflater.inflate(R.layout.item_cart_line, itemsContainer, false);
                ((TextView) itemView.findViewById(R.id.cartItemName)).setText(item.name);
                ((TextView) itemView.findViewById(R.id.cartItemPrice)).setText(MoneyFormat.format(this, item.lineTotal));
                TextView optionSummary = itemView.findViewById(R.id.cartItemOptions); optionSummary.setText(item.optionText); optionSummary.setVisibility(item.optionText.isEmpty() ? View.GONE : View.VISIBLE);
                TextView optionNote = itemView.findViewById(R.id.cartItemNote); optionNote.setVisibility(View.GONE);
                ((TextView) itemView.findViewById(R.id.cartItemQty)).setText("x" + item.quantity);
                com.coffeeshop.client.ui.common.ImageLoader.load((ImageView) itemView.findViewById(R.id.cartItemImage), item.productId, item.imageRes);

                itemView.findViewById(R.id.btnCartMinus).setVisibility(View.GONE);
                itemView.findViewById(R.id.btnCartPlus).setVisibility(View.GONE);
                itemView.findViewById(R.id.btnRemoveCartItem).setVisibility(View.GONE);
                itemView.findViewById(R.id.cartItemCheck).setVisibility(View.GONE);

                itemsContainer.addView(itemView);
            }
        }

        pointsEarnedText.setVisibility(View.GONE);
        View shippingRow = (View) shippingText.getParent();
        View discountRow = (View) discountText.getParent();
        TextView localTotalsNote = findViewById(R.id.detailLocalTotalsNote);
        OrderTotals.Result totals = order.hasLocalTotals
                ? OrderTotals.payable(order.total, order.extrasItemsSubtotal, order.shippingFee, order.discount)
                : OrderTotals.payable(order.total, (Integer) null, null);
        subtotalText.setText(MoneyFormat.format(this, totals.itemsSubtotal));
        shippingRow.setVisibility(totals.hasLocalAdjustments ? View.VISIBLE : View.GONE);
        discountRow.setVisibility(totals.hasLocalAdjustments ? View.VISIBLE : View.GONE);
        localTotalsNote.setVisibility(totals.hasLocalAdjustments ? View.VISIBLE : View.GONE);
        shippingText.setText(MoneyFormat.format(this, order.shippingFee));

        discountLabel.setText(R.string.order_discount);
        discountText.setText("-" + MoneyFormat.format(this, order.discount));

        totalText.setText(MoneyFormat.format(this, totals.amount));

        pointsEarnedText.setVisibility(View.GONE);
        long backendId = getIntent().getLongExtra("orderBackendId", OrderRepository.getBackendId(order.id));
        if (backendId > 0) loadHistory(backendId);

        btnReorder.setOnClickListener(v -> beginReorder(order));
    }

    private void beginReorder(Order order) {
        if (reordering) return;
        reordering = true;
        btnReorder.setEnabled(false);
        if (!CatalogStore.isLoaded()) {
            btnReorder.setText(R.string.orders_loading_menu);
            CatalogStore.load(this, new CatalogStore.LoadCallback() {
            @Override public void onLoaded() { if (UiGuard.isAlive(OrderDetailActivity.this)) performReorder(order); }
            @Override public void onError(String message) { if (UiGuard.isAlive(OrderDetailActivity.this)) { reordering=false; btnReorder.setEnabled(true); btnReorder.setText(R.string.order_detail_reorder_button); Toast.makeText(OrderDetailActivity.this, message, Toast.LENGTH_LONG).show(); } }
            });
        } else performReorder(order);
    }

    private void performReorder(Order order) {
        long backendId = getIntent().getLongExtra("orderBackendId", OrderRepository.getBackendId(order.id));
        OrderExtras extras = backendId > 0 ? OrderExtrasStore.get(this, SessionManager.getEmail(this), backendId) : null;
        OrderRepository.ReorderResult result = OrderRepository.reorderFromHistory(this, order, extras);
        if (result.limit != null) {
            reordering = false;
            btnReorder.setEnabled(true);
            btnReorder.setText(R.string.order_detail_reorder_button);
            Toast.makeText(this, result.limit == com.coffeeshop.client.data.CartRepository.ChangeResult.LIMIT_PRODUCTS ? R.string.cart_limit_products : R.string.cart_limit_quantity, Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, CartActivity.class));
            return;
        }
        if (result.added == 0) { reordering = false; btnReorder.setEnabled(true); btnReorder.setText(R.string.order_detail_reorder_button); Toast.makeText(this, R.string.order_reorder_none_available, Toast.LENGTH_LONG).show(); return; }
        Toast.makeText(this, getString(R.string.order_reorder_added, result.added) + (result.skipped > 0 ? getString(R.string.order_reorder_skipped, result.skipped) : ""), Toast.LENGTH_LONG).show();
        startActivity(new Intent(this, CartActivity.class));
    }

    private void loadHistory(long backendId) {
        View section = findViewById(R.id.detailHistorySection);
        LinearLayout container = findViewById(R.id.detailHistoryContainer);
        android.widget.ProgressBar progress = findViewById(R.id.detailHistoryProgress);
        section.setVisibility(View.VISIBLE); progress.setVisibility(View.VISIBLE);
        OrderRepository.fetchOrderHistory(this, backendId, new OrderRepository.HistoryCallback() {
            @Override public void onSuccess(List<OrderStatusHistoryDto> history) {
                if (!UiGuard.isAlive(OrderDetailActivity.this)) return;
                progress.setVisibility(View.GONE);
                if (history == null || history.isEmpty()) { section.setVisibility(View.GONE); return; }
                Collections.sort(history, new Comparator<OrderStatusHistoryDto>() {
                    @Override public int compare(OrderStatusHistoryDto a, OrderStatusHistoryDto b) { String x=a.changedAt==null?"":a.changedAt; String y=b.changedAt==null?"":b.changedAt; return x.compareTo(y); }
                });
                container.removeAllViews();
                for (OrderStatusHistoryDto row : history) {
                    TextView line = new TextView(OrderDetailActivity.this);
                    String title = row.fromStatus == null ? getString(R.string.order_history_created) : getString(R.string.order_history_transition, OrderStatusUiText(row.fromStatus), OrderStatusUiText(row.toStatus));
                    line.setText("• " + title + (row.changedAt == null ? "" : "\n  " + com.coffeeshop.client.model.OrderMapper.formatCreatedAt(row.changedAt)));
                    line.setTextColor(getColor(R.color.coffee_text)); line.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,getResources().getDimension(R.dimen.text_caption)); line.setPadding(0, 8, 0, 4); container.addView(line);
                }
            }
            @Override public void onError(String message, boolean authExpired) { if (UiGuard.isAlive(OrderDetailActivity.this)) { progress.setVisibility(View.GONE); section.setVisibility(View.GONE); if (authExpired) AuthExpiredHelper.handle(OrderDetailActivity.this, message, REQUEST_LOGIN); } }
        });
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_LOGIN) {
            if (resultCode == RESULT_OK) loadOrderDetail(); else finish();
        }
    }

    private String OrderStatusUiText(String status) { return getString(OrderStatusUi.labelRes(com.coffeeshop.client.model.OrderMapper.mapStatus(status))); }

}
