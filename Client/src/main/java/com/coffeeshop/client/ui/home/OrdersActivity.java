package com.coffeeshop.client.ui.home;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.DiffUtil;
import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.ui.auth.LoginActivity;
import com.coffeeshop.client.model.OrderStatusUi;
import com.coffeeshop.client.ui.common.MoneyFormat;
import com.coffeeshop.client.ui.common.AuthExpiredHelper;
import com.coffeeshop.client.ui.common.UiGuard;
import com.google.android.material.snackbar.Snackbar;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.coffeeshop.client.R;
import com.coffeeshop.client.catalog.ui.ProductListActivity;
import com.coffeeshop.client.data.OrderRepository;
import com.coffeeshop.client.model.CartItem;
import com.coffeeshop.client.model.Order;
import com.coffeeshop.client.model.OrderTotals;
import com.coffeeshop.client.model.OrderStatus;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.SystemInsets;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class OrdersActivity extends Activity {

    private enum State { NOT_LOGGED_IN, LOADING, CONTENT, EMPTY_ALL, EMPTY_FILTER, ERROR }

    private OrderStatus selectedFilter = null; // null = Tất cả
    private TextView chipAll, chipPreparing, chipCompleted, chipCancelled;
    private RecyclerView recyclerView;
    private View emptyView;
    private OrderHistoryAdapter adapter;
    private View authView, filterBar;
    private SwipeRefreshLayout swipeRefresh;
    private View errorView, filterEmptyView, progressView;
    private static final int REQUEST_LOGIN = 801;
    private boolean loading;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_orders);
        SystemInsets.applyEdgeToEdge(this);
        FontUtils.applyInter(findViewById(android.R.id.content));

        ((TextView) findViewById(R.id.ordersTitle)).setTypeface(FontUtils.lora(this, 600));

        findViewById(R.id.ordersBack).setOnClickListener(v -> finish());

        chipAll = findViewById(R.id.chipOrderAll);
        chipPreparing = findViewById(R.id.chipOrderPreparing);
        chipCompleted = findViewById(R.id.chipOrderCompleted);
        chipCancelled = findViewById(R.id.chipOrderCancelled);

        recyclerView = findViewById(R.id.ordersRecyclerView);
        emptyView = findViewById(R.id.ordersEmptyView);
        authView = findViewById(R.id.ordersAuthView);
        errorView = findViewById(R.id.ordersErrorView);
        filterEmptyView = findViewById(R.id.ordersFilterEmptyView);
        progressView = findViewById(R.id.ordersProgress);
        findViewById(R.id.ordersRetryButton).setOnClickListener(v -> loadOrders());
        swipeRefresh = findViewById(R.id.ordersSwipeRefresh);
        swipeRefresh.setColorSchemeResources(R.color.coffee_brown);
        swipeRefresh.setOnRefreshListener(this::loadOrders);
        filterBar = (View) chipAll.getParent().getParent();
        findViewById(R.id.ordersLoginButton).setOnClickListener(v -> {
            Intent login = new Intent(this, com.coffeeshop.client.ui.auth.EmailLoginActivity.class);
            login.putExtra(LoginActivity.EXTRA_RETURN_AFTER_LOGIN, true);
            startActivityForResult(login, REQUEST_LOGIN);
        });

        findViewById(R.id.btnOrderNow).setOnClickListener(v -> {
            Intent intent = new Intent(this, HomeActivity.class);
            intent.putExtra(HomeActivity.EXTRA_OPEN_ORDER, true);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });

        adapter = new OrderHistoryAdapter(order -> {
            Intent intent = new Intent(this, OrderDetailActivity.class);
            intent.putExtra("orderId", order.id);
            intent.putExtra("orderBackendId", OrderRepository.getBackendId(order.id));
            startActivity(intent);
        });

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        chipAll.setOnClickListener(v -> selectFilter(null));
        chipPreparing.setOnClickListener(v -> selectFilter(OrderStatus.PREPARING));
        chipCompleted.setOnClickListener(v -> selectFilter(OrderStatus.COMPLETED));
        chipCancelled.setOnClickListener(v -> selectFilter(OrderStatus.CANCELLED));

        if (savedInstanceState != null) selectedFilter = (OrderStatus) savedInstanceState.getSerializable("orders_filter");
        selectFilter(selectedFilter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (SessionManager.isLoggedIn(this)) {
            if (OrderRepository.getOrders(this).isEmpty()) showState(State.LOADING);
            else selectFilter(selectedFilter);
            loadOrders();
        } else {
            showAuth();
        }
    }

    @Override protected void onSaveInstanceState(Bundle outState) {
        outState.putSerializable("orders_filter", selectedFilter);
        super.onSaveInstanceState(outState);
    }

    private void loadOrders() {
        if (loading) { swipeRefresh.setRefreshing(false); return; }
        if (!SessionManager.isLoggedIn(this)) { swipeRefresh.setRefreshing(false); showState(State.NOT_LOGGED_IN); return; }
        loading = true;
        boolean hasData = !OrderRepository.getOrders(this).isEmpty();
        if (!hasData) showState(State.LOADING);
        OrderRepository.fetchMyOrders(this, new OrderRepository.OrdersCallback() {
            @Override public void onSuccess(List<Order> orders) { loading=false; if (UiGuard.isAlive(OrdersActivity.this)) { swipeRefresh.setRefreshing(false); selectFilter(selectedFilter); } }
            @Override public void onError(String message, boolean authExpired) { loading=false; if (UiGuard.isAlive(OrdersActivity.this)) { swipeRefresh.setRefreshing(false); if (authExpired) { showState(State.NOT_LOGGED_IN); AuthExpiredHelper.handle(OrdersActivity.this, message, REQUEST_LOGIN); } else if (hasData) { selectFilter(selectedFilter); Toast.makeText(OrdersActivity.this, message, Toast.LENGTH_LONG).show(); } else showState(State.ERROR); } }
        });
    }

    private void showAuth() {
        showState(State.NOT_LOGGED_IN);
    }

    private void showState(State state) {
        swipeRefresh.setRefreshing(false);
        swipeRefresh.setEnabled(state != State.NOT_LOGGED_IN);
        authView.setVisibility(state == State.NOT_LOGGED_IN ? View.VISIBLE : View.GONE);
        progressView.setVisibility(state == State.LOADING ? View.VISIBLE : View.GONE);
        errorView.setVisibility(state == State.ERROR ? View.VISIBLE : View.GONE);
        filterEmptyView.setVisibility(state == State.EMPTY_FILTER ? View.VISIBLE : View.GONE);
        emptyView.setVisibility(state == State.EMPTY_ALL ? View.VISIBLE : View.GONE);
        filterBar.setVisibility(state == State.CONTENT || state == State.EMPTY_FILTER ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(state == State.CONTENT ? View.VISIBLE : View.GONE);
        if (state == State.NOT_LOGGED_IN) adapter.submit(new ArrayList<>());
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_LOGIN) {
            if (resultCode == RESULT_OK) loadAfterLogin();
            else showState(State.NOT_LOGGED_IN);
        }
    }
    private void loadAfterLogin() {
        if (!SessionManager.isLoggedIn(this)) return;
        showState(OrderRepository.getOrders(this).isEmpty() ? State.LOADING : State.CONTENT);
        loadOrders();
    }

    private void selectFilter(OrderStatus filter) {
        selectedFilter = filter;
        updateChipStyles();

        List<Order> all = OrderRepository.getOrders(this);
        List<Order> filtered = new ArrayList<>();
        for (Order o : all) {
            if (filter == null || o.status == filter || (filter == OrderStatus.PREPARING && o.status == OrderStatus.PENDING)) {
                filtered.add(o);
            }
        }

        if (filtered.isEmpty()) {
            if (all.isEmpty()) {
                ((TextView) findViewById(R.id.ordersEmptyTitle)).setText(R.string.orders_empty_title);
                findViewById(R.id.btnOrderNow).setVisibility(View.VISIBLE);
                showState(State.EMPTY_ALL);
            } else showState(State.EMPTY_FILTER);
        } else {
            showState(State.CONTENT);
            adapter.submit(filtered);
        }
    }

    private void updateChipStyles() {
        updateChip(chipAll, selectedFilter == null);
        updateChip(chipPreparing, selectedFilter == OrderStatus.PREPARING);
        updateChip(chipCompleted, selectedFilter == OrderStatus.COMPLETED);
        updateChip(chipCancelled, selectedFilter == OrderStatus.CANCELLED);
    }

    private void updateChip(TextView chip, boolean isSelected) {
        if (chip == null) return;
        chip.setBackgroundResource(isSelected ? R.drawable.bg_category_chip_selected : R.drawable.bg_category_chip);
        chip.setTextColor(getColor(isSelected ? R.color.coffee_surface : R.color.coffee_muted));
    }

    private static class OrderHistoryAdapter extends RecyclerView.Adapter<OrderHistoryAdapter.Holder> {
        interface OnOrderClick { void onClick(Order order); }
        private final List<Order> items = new ArrayList<>();
        private final OnOrderClick listener;

        OrderHistoryAdapter(OnOrderClick listener) { this.listener = listener; }

        void submit(List<Order> orders) {
            List<Order> next = orders == null ? new ArrayList<>() : new ArrayList<>(orders);
            DiffUtil.DiffResult diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
                @Override public int getOldListSize() { return items.size(); }
                @Override public int getNewListSize() { return next.size(); }
                @Override public boolean areItemsTheSame(int oldPosition, int newPosition) { return items.get(oldPosition).id.equals(next.get(newPosition).id); }
                @Override public boolean areContentsTheSame(int oldPosition, int newPosition) { Order a=items.get(oldPosition), b=next.get(newPosition); return a.status==b.status && a.total==b.total; }
            });
            items.clear(); items.addAll(next); diff.dispatchUpdatesTo(this);
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_order_history, parent, false);
            return new Holder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            Order order = items.get(position);
            h.code.setText(order.id);
            h.date.setText(order.createdAt);
            OrderTotals.Result totals = order.hasLocalTotals
                    ? OrderTotals.payable(order.total, order.extrasItemsSubtotal, order.shippingFee, order.discount)
                    : OrderTotals.payable(order.total, (Integer) null, null);
            h.total.setText(h.itemView.getContext().getString(R.string.order_payable_label) + ": "
                    + MoneyFormat.format(h.itemView.getContext(), totals.amount));
            h.localTotalsNote.setVisibility(totals.hasLocalAdjustments ? View.VISIBLE : View.GONE);

            StringBuilder summary = new StringBuilder();
            int totalCount = 0;
            if (order.items != null) {
                for (int i = 0; i < order.items.size(); i++) {
                    CartItem ci = order.items.get(i);
                    totalCount += ci.quantity;
                    if (i < 2) {
                        if (summary.length() > 0) summary.append(", ");
                        summary.append(ci.product.name).append(" (x").append(ci.quantity).append(")");
                    }
                }
            }
            h.summary.setText(summary.toString());
            h.itemCount.setText(h.itemView.getContext().getString(R.string.order_item_count_format, totalCount));

            h.statusChip.setText(h.itemView.getContext().getString(OrderStatusUi.labelRes(order.status)));
            h.statusChip.setBackgroundColor(OrderStatusUi.background(h.itemView.getContext(), order.status));
            h.statusChip.setTextColor(OrderStatusUi.foreground(h.itemView.getContext(), order.status));

            h.cardRoot.setOnClickListener(v -> { if (listener != null) listener.onClick(order); });
        }

        @Override
        public int getItemCount() { return items.size(); }

        static class Holder extends RecyclerView.ViewHolder {
            final View cardRoot;
            final TextView code, date, statusChip, summary, itemCount, total, localTotalsNote;

            Holder(View v) {
                super(v);
                cardRoot = v.findViewById(R.id.orderCardRoot);
                code = v.findViewById(R.id.orderCardId);
                date = v.findViewById(R.id.orderCardDate);
                statusChip = v.findViewById(R.id.orderCardStatusChip);
                summary = v.findViewById(R.id.orderCardItemsSummary);
                itemCount = v.findViewById(R.id.orderCardItemCount);
                total = v.findViewById(R.id.orderCardTotal);
                localTotalsNote = v.findViewById(R.id.orderCardLocalTotalsNote);
            }
        }
    }
}
