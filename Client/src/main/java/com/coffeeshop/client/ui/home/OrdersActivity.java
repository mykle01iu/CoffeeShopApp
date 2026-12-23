package com.coffeeshop.client.ui.home;

import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.coffeeshop.client.R;
import com.coffeeshop.client.catalog.data.CatalogStore;
import com.coffeeshop.client.data.CartRepository;
import com.coffeeshop.client.data.RemoteReviewRepository;
import com.coffeeshop.client.data.OrderExtrasStore;
import com.coffeeshop.client.data.OrderRepository;
import com.coffeeshop.client.data.ReviewRepository;
import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.model.CartItem;
import com.coffeeshop.client.model.Order;
import com.coffeeshop.client.model.OrderExtras;
import com.coffeeshop.client.model.OrderStatus;
import com.coffeeshop.client.model.OrderStatusUi;
import com.coffeeshop.client.model.OrderTotals;
import com.coffeeshop.client.ui.auth.LoginActivity;
import com.coffeeshop.client.ui.common.AuthExpiredHelper;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.ImageLoader;
import com.coffeeshop.client.ui.common.MmToast;
import com.coffeeshop.client.ui.common.MoneyFormat;
import com.coffeeshop.client.ui.common.SystemInsets;
import com.coffeeshop.client.ui.common.UiGuard;

import java.util.ArrayList;
import java.util.List;

public class OrdersActivity extends AppCompatActivity {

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
        swipeRefresh.setColorSchemeResources(R.color.mm_brown_accent);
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

        adapter = new OrderHistoryAdapter(new OrderHistoryAdapter.OnOrderActionListener() {
            @Override public void onOpenDetail(Order order) { openOrderDetail(order); }
            @Override public void onCancel(Order order) {
                OrderRepository.cancelOrderRemote(OrdersActivity.this, order.id, "Khách hàng huỷ đơn",
                        new OrderRepository.PlaceOrderCallback() {
                            @Override public void onSuccess(Order updated) {
                                if (UiGuard.isAlive(OrdersActivity.this)) {
                                    selectFilter(selectedFilter);
                                    MmToast.show(OrdersActivity.this, "Đã huỷ đơn " + order.id);
                                }
                            }
                            @Override public void onError(String message, boolean authExpired) {
                                if (UiGuard.isAlive(OrdersActivity.this)) {
                                    MmToast.showError(OrdersActivity.this, message, null);
                                }
                            }
                        });
            }
            @Override public void onRate(Order order) {
                ReviewSheet.newInstance(order.id, RemoteReviewRepository.formatOrderSummary(order), order.createdAt)
                        .show(getSupportFragmentManager(), "ReviewSheet");
            }
            @Override public void onReorder(Order order) { beginReorder(order); }
        }, new RemoteReviewRepository(this));
        getSupportFragmentManager().setFragmentResultListener(
                ReviewSheet.RESULT_KEY, this, (key, bundle) -> selectFilter(selectedFilter));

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

    private boolean reordering;

    private void openOrderDetail(Order order) {
        Intent intent = new Intent(this, OrderDetailActivity.class);
        intent.putExtra("orderId", order.id);
        intent.putExtra("orderBackendId", OrderRepository.getBackendId(order.id));
        startActivity(intent);
    }

    private void beginReorder(Order order) {
        if (reordering) return;
        reordering = true;
        if (!CatalogStore.isLoaded()) {
            MmToast.show(this, getString(R.string.orders_loading_menu));
            CatalogStore.load(this, new CatalogStore.LoadCallback() {
                @Override public void onLoaded() { if (UiGuard.isAlive(OrdersActivity.this)) performReorder(order); }
                @Override public void onError(String message) {
                    if (UiGuard.isAlive(OrdersActivity.this)) {
                        reordering = false;
                        MmToast.showError(OrdersActivity.this, message, null);
                    }
                }
            });
        } else {
            performReorder(order);
        }
    }

    private void performReorder(Order order) {
        reordering = false;
        long backendId = OrderRepository.getBackendId(order.id);
        OrderExtras extras = backendId > 0 ? OrderExtrasStore.get(this, SessionManager.getEmail(this), backendId) : null;
        OrderRepository.ReorderResult result = OrderRepository.reorderFromHistory(this, order, extras);
        if (result.limit != null) {
            MmToast.showError(this, getString(result.limit == CartRepository.ChangeResult.LIMIT_PRODUCTS
                    ? R.string.cart_limit_products : R.string.cart_limit_quantity), null);
            return;
        }
        if (result.added == 0) {
            MmToast.showError(this, getString(R.string.order_reorder_none_available), null);
            return;
        }
        String msg = getString(R.string.order_reorder_added, result.added)
                + (result.skipped > 0 ? getString(R.string.order_reorder_skipped, result.skipped) : "");
        MmToast.show(this, msg);
        Intent intent = new Intent(this, HomeActivity.class);
        intent.putExtra(HomeActivity.EXTRA_OPEN_ORDER, true);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private void updateChip(TextView chip, boolean isSelected) {
        if (chip == null) return;
        chip.setBackgroundResource(isSelected ? R.drawable.bg_order_chip_on : R.drawable.bg_order_chip_off);
        chip.setTextColor(ContextCompat.getColor(this, isSelected ? R.color.mm_brown_card : R.color.mm_brown_nav_inactive));
    }

    private static class OrderHistoryAdapter extends RecyclerView.Adapter<OrderHistoryAdapter.Holder> {
        interface OnOrderActionListener {
            void onOpenDetail(Order order);
            void onCancel(Order order);
            void onRate(Order order);
            void onReorder(Order order);
        }

        private final List<Order> items = new ArrayList<>();
        private final OnOrderActionListener listener;
        private final ReviewRepository reviewRepo;

        OrderHistoryAdapter(OnOrderActionListener listener, ReviewRepository reviewRepo) {
            this.listener = listener;
            this.reviewRepo = reviewRepo;
        }

        void submit(List<Order> orders) {
            List<Order> next = orders == null ? new ArrayList<>() : new ArrayList<>(orders);
            DiffUtil.DiffResult diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
                @Override public int getOldListSize() { return items.size(); }
                @Override public int getNewListSize() { return next.size(); }
                @Override public boolean areItemsTheSame(int oldPosition, int newPosition) { return items.get(oldPosition).id.equals(next.get(newPosition).id); }
                @Override public boolean areContentsTheSame(int oldPosition, int newPosition) {
                    Order a = items.get(oldPosition), b = next.get(newPosition);
                    return a.status == b.status && a.total == b.total
                            && java.util.Objects.equals(a.rating, b.rating)
                            && java.util.Objects.equals(a.reviewText, b.reviewText);
                }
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
            Context ctx = h.itemView.getContext();
            Order order = items.get(position);
            h.code.setText(order.id);
            String receiveLabel = ctx.getString(order.address != null && !order.address.trim().isEmpty()
                    ? R.string.order_receive_delivery : R.string.order_receive_dinein);
            h.date.setText(ctx.getString(R.string.order_history_date_format, order.createdAt, receiveLabel));

            OrderTotals.Result totals = order.hasLocalTotals
                    ? OrderTotals.payable(order.total, order.extrasItemsSubtotal, order.shippingFee, order.discount)
                    : OrderTotals.payable(order.total, (Integer) null, null);
            h.total.setText(MoneyFormat.format(ctx, totals.amount));

            h.thumbsRow.removeAllViews();
            StringBuilder summary = new StringBuilder();
            if (order.items != null && !order.items.isEmpty()) {
                int thumbCount = Math.min(3, order.items.size());
                int thumbSize = dp(ctx, 40);
                int thumbMargin = dp(ctx, 6);
                for (int i = 0; i < thumbCount; i++) {
                    CartItem ci = order.items.get(i);
                    ImageView img = new ImageView(ctx);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(thumbSize, thumbSize);
                    if (i < thumbCount - 1) lp.setMarginEnd(thumbMargin);
                    img.setLayoutParams(lp);
                    img.setBackgroundResource(R.drawable.bg_order_btn_soft);
                    img.setClipToOutline(true);
                    img.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    ImageLoader.load(img, ci.product);
                    h.thumbsRow.addView(img);
                }
                int nameLimit = Math.min(2, order.items.size());
                for (int i = 0; i < nameLimit; i++) {
                    if (i > 0) summary.append(", ");
                    summary.append(order.items.get(i).product.name);
                }
                if (order.items.size() > 2) {
                    summary.append(" +").append(order.items.size() - 2);
                } else if (order.items.size() == 1) {
                    summary.append(" \u00d7").append(order.items.get(0).quantity);
                }
            }
            h.summary.setText(summary.toString());

            h.statusChip.setText(ctx.getString(OrderStatusUi.labelRes(order.status)));
            GradientDrawable pill = new GradientDrawable();
            pill.setCornerRadius(dp(ctx, 8));
            pill.setColor(OrderStatusUi.background(ctx, order.status));
            h.statusChip.setBackground(pill);
            h.statusChip.setTextColor(OrderStatusUi.foreground(ctx, order.status));

            bindActionButtons(h, ctx, order);
            h.cardRoot.setOnClickListener(v -> { if (listener != null) listener.onOpenDetail(order); });
        }

        private void bindActionButtons(Holder h, Context ctx, Order order) {
            if (order.status == OrderStatus.PENDING) {
                h.btnLeft.setVisibility(View.VISIBLE);
                h.btnLeft.setText(R.string.order_history_cancel_btn);
                h.btnLeft.setBackgroundResource(R.drawable.bg_order_btn_outline);
                h.btnLeft.setTextColor(ContextCompat.getColor(ctx, R.color.mm_brown_text));
                h.btnLeft.setOnClickListener(v -> { if (listener != null) listener.onCancel(order); });

                h.btnRight.setText(R.string.order_history_detail_btn);
                h.btnRight.setBackgroundResource(R.drawable.bg_order_btn_soft);
                h.btnRight.setTextColor(ContextCompat.getColor(ctx, R.color.mm_brown_accent));
                h.btnRight.setOnClickListener(v -> { if (listener != null) listener.onOpenDetail(order); });
            } else if (order.status == OrderStatus.PREPARING) {
                h.btnLeft.setVisibility(View.GONE);
                h.btnRight.setText(R.string.order_history_detail_btn);
                h.btnRight.setBackgroundResource(R.drawable.bg_order_btn_soft);
                h.btnRight.setTextColor(ContextCompat.getColor(ctx, R.color.mm_brown_accent));
                h.btnRight.setOnClickListener(v -> { if (listener != null) listener.onOpenDetail(order); });
            } else if (order.status == OrderStatus.COMPLETED) {
                com.coffeeshop.client.model.OrderReview existingReview = reviewRepo instanceof RemoteReviewRepository
                        ? ((RemoteReviewRepository) reviewRepo).getReviewForOrder(order.id)
                        : null;
                boolean reviewed = existingReview != null || (reviewRepo != null && reviewRepo.hasReviewed(order.id));
                h.btnLeft.setVisibility(View.VISIBLE);
                if (reviewed) {
                    int stars = existingReview != null ? existingReview.rating : (order.rating != null ? order.rating : 5);
                    h.btnLeft.setText("★ " + stars + "/5 · Đã đánh giá");
                    h.btnLeft.setBackgroundResource(R.drawable.bg_order_btn_outline);
                    h.btnLeft.setTextColor(ContextCompat.getColor(ctx, R.color.mm_brown_text));
                    h.btnLeft.setOnClickListener(v -> showExistingReviewDialog(ctx, order, existingReview));
                } else {
                    h.btnLeft.setText(R.string.order_history_rate_btn);
                    h.btnLeft.setBackgroundResource(R.drawable.bg_order_btn_outline);
                    h.btnLeft.setTextColor(ContextCompat.getColor(ctx, R.color.mm_brown_text));
                    h.btnLeft.setOnClickListener(v -> { if (listener != null) listener.onRate(order); });
                }

                h.btnRight.setText(R.string.order_history_reorder_btn);
                h.btnRight.setBackgroundResource(R.drawable.bg_order_btn_accent);
                h.btnRight.setTextColor(ContextCompat.getColor(ctx, R.color.mm_brown_card));
                h.btnRight.setOnClickListener(v -> { if (listener != null) listener.onReorder(order); });
            } else {
                h.btnLeft.setVisibility(View.GONE);
                h.btnRight.setText(R.string.order_history_reorder_btn);
                h.btnRight.setBackgroundResource(R.drawable.bg_order_btn_accent);
                h.btnRight.setTextColor(ContextCompat.getColor(ctx, R.color.mm_brown_card));
                h.btnRight.setOnClickListener(v -> { if (listener != null) listener.onReorder(order); });
            }
        }

        private static int dp(Context ctx, int dp) {
            return Math.round(dp * ctx.getResources().getDisplayMetrics().density);
        }

        private static void showExistingReviewDialog(
                Context ctx, Order order, com.coffeeshop.client.model.OrderReview review) {
            int stars = review != null ? review.rating : (order.rating != null ? order.rating : 5);
            StringBuilder starLine = new StringBuilder();
            for (int i = 0; i < 5; i++) starLine.append(i < stars ? "★" : "☆");
            String comment = review != null && review.comment != null && !review.comment.trim().isEmpty()
                    ? review.comment.trim()
                    : (order.reviewText != null && !order.reviewText.trim().isEmpty()
                    ? order.reviewText.trim()
                    : "Không có nhận xét thêm.");
            String date = review != null && review.createdAt != null && !review.createdAt.isEmpty()
                    ? review.createdAt
                    : (order.reviewedAt != null ? order.reviewedAt : "");
            String body = starLine + " (" + stars + "/5)\n\n" + comment
                    + (date.isEmpty() ? "" : "\n\nĐánh giá lúc: " + date);
            new androidx.appcompat.app.AlertDialog.Builder(ctx)
                    .setTitle("Đánh giá đơn " + order.id)
                    .setMessage(body)
                    .setPositiveButton("Đóng", null)
                    .show();
        }

        @Override
        public int getItemCount() { return items.size(); }

        static class Holder extends RecyclerView.ViewHolder {
            final View cardRoot;
            final TextView code, date, statusChip, summary, total, btnLeft, btnRight;
            final LinearLayout thumbsRow;

            Holder(View v) {
                super(v);
                cardRoot = v.findViewById(R.id.orderCardRoot);
                code = v.findViewById(R.id.orderCardId);
                date = v.findViewById(R.id.orderCardDate);
                statusChip = v.findViewById(R.id.orderCardStatusChip);
                thumbsRow = v.findViewById(R.id.orderCardThumbs);
                summary = v.findViewById(R.id.orderCardItemsSummary);
                total = v.findViewById(R.id.orderCardTotal);
                btnLeft = v.findViewById(R.id.orderCardBtnLeft);
                btnRight = v.findViewById(R.id.orderCardBtnRight);
            }
        }
    }
}
