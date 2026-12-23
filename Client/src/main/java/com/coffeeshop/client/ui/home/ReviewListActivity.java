package com.coffeeshop.client.ui.home;

import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.RemoteReviewRepository;
import com.coffeeshop.client.data.OrderRepository;
import com.coffeeshop.client.data.ReviewRepository;
import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.model.CartItem;
import com.coffeeshop.client.model.Order;
import com.coffeeshop.client.model.OrderReview;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.ImageLoader;
import com.coffeeshop.client.ui.common.UiGuard;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Màn Danh sách đánh giá đơn hàng (2 tab: Chờ đánh giá / Đã đánh giá). */
public class ReviewListActivity extends AppCompatActivity {

    private TabLayout tabLayout;
    private RecyclerView recyclerView;
    private View emptyView;
    private TextView emptyText;
    private ReviewRepository reviewRepo;
    private ReviewAdapter adapter;
    private int currentTab = 0;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        WindowInsetsControllerCompat ctrl = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        ctrl.setAppearanceLightStatusBars(true);

        setContentView(R.layout.activity_review_list);
        FontUtils.applyInter(findViewById(android.R.id.content));

        View topBar = findViewById(R.id.reviewTopBar);
        recyclerView = findViewById(R.id.reviewRecyclerView);
        emptyView = findViewById(R.id.reviewEmptyView);
        emptyText = findViewById(R.id.reviewEmptyText);
        tabLayout = findViewById(R.id.reviewTabLayout);

        int initTop = topBar.getPaddingTop();
        int initBottom = recyclerView.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.reviewListRoot), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            topBar.setPadding(topBar.getPaddingLeft(), initTop + bars.top,
                    topBar.getPaddingRight(), topBar.getPaddingBottom());
            recyclerView.setPadding(recyclerView.getPaddingLeft(), recyclerView.getPaddingTop(),
                    recyclerView.getPaddingRight(), initBottom + bars.bottom);
            return insets;
        });

        findViewById(R.id.reviewBackBtn).setOnClickListener(v -> finish());

        reviewRepo = new RemoteReviewRepository(this);
        adapter = new ReviewAdapter(order -> {
            String summary = RemoteReviewRepository.formatOrderSummary(order);
            ReviewSheet.newInstance(order.id, summary, order.createdAt)
                    .show(getSupportFragmentManager(), "ReviewSheet");
        });

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        tabLayout.addTab(tabLayout.newTab().setText(getString(R.string.review_tab_pending, 0)));
        tabLayout.addTab(tabLayout.newTab().setText(R.string.review_tab_done));
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) {
                currentTab = tab.getPosition();
                renderTab();
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) { }
            @Override public void onTabReselected(TabLayout.Tab tab) { }
        });

        getSupportFragmentManager().setFragmentResultListener(
                ReviewSheet.RESULT_KEY, this, (key, bundle) -> refreshData());

        refreshData();
        if (SessionManager.isLoggedIn(this)) {
            OrderRepository.fetchMyOrders(this, new OrderRepository.OrdersCallback() {
                @Override public void onSuccess(List<Order> orders) {
                    if (UiGuard.isAlive(ReviewListActivity.this)) refreshData();
                }
                @Override public void onError(String message, boolean authExpired) { }
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshData();
    }

    private void refreshData() {
        List<Order> pending = reviewRepo.getPendingReviews();
        TabLayout.Tab tab0 = tabLayout.getTabAt(0);
        if (tab0 != null) {
            tab0.setText(getString(R.string.review_tab_pending, pending.size()));
        }
        renderTab();
    }

    private void renderTab() {
        List<Order> pending = reviewRepo.getPendingReviews();
        List<OrderReview> done = reviewRepo.getMyReviews();
        Map<String, Order> orderMap = new HashMap<>();
        for (Order o : OrderRepository.getOrders(this)) {
            if (o != null) orderMap.put(o.id, o);
        }

        if (currentTab == 0) {
            adapter.submitPending(pending);
            boolean empty = pending.isEmpty();
            emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
            recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
            emptyText.setText(R.string.review_empty_pending);
        } else {
            adapter.submitDone(done, orderMap);
            boolean empty = done.isEmpty();
            emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
            recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
            emptyText.setText(R.string.review_empty_done);
        }
    }

    private static class ReviewAdapter extends RecyclerView.Adapter<ReviewAdapter.Holder> {
        interface OnReviewClick { void onReview(Order order); }

        private final OnReviewClick listener;
        private boolean isPendingMode = true;
        private final List<Order> pendingItems = new ArrayList<>();
        private final List<OrderReview> doneItems = new ArrayList<>();
        private Map<String, Order> orderById = new HashMap<>();

        ReviewAdapter(OnReviewClick listener) {
            this.listener = listener;
        }

        void submitPending(List<Order> list) {
            isPendingMode = true;
            pendingItems.clear();
            if (list != null) pendingItems.addAll(list);
            notifyDataSetChanged();
        }

        void submitDone(List<OrderReview> list, Map<String, Order> orderMap) {
            isPendingMode = false;
            doneItems.clear();
            if (list != null) doneItems.addAll(list);
            orderById = orderMap != null ? orderMap : new HashMap<>();
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_review_order, parent, false);
            return new Holder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            Context ctx = h.itemView.getContext();
            if (isPendingMode) {
                Order order = pendingItems.get(position);
                h.orderId.setText(formatOrdererTitle(ctx, order, order.id));
                h.date.setText(order.createdAt);
                bindThumbs(h.thumbs, ctx, order);
                h.summary.setText(RemoteReviewRepository.formatOrderSummary(order));
                bindStars(h.starsRow, ctx, 0, true);
                h.selectedTags.setVisibility(View.GONE);
                h.commentText.setVisibility(View.GONE);
                h.actionBtn.setVisibility(View.VISIBLE);
                h.beansRow.setVisibility(View.VISIBLE);
                h.actionBtn.setOnClickListener(v -> {
                    if (listener != null) listener.onReview(order);
                });
                h.itemView.setOnClickListener(v -> openOrderDetail(ctx, order.id));
            } else {
                OrderReview review = doneItems.get(position);
                Order order = orderById.get(review.orderId);
                h.orderId.setText(formatOrdererTitle(ctx, order, review.orderId));
                h.date.setText(review.createdAt);
                bindThumbs(h.thumbs, ctx, order);
                String summary = !review.orderSummary.isEmpty()
                        ? review.orderSummary
                        : RemoteReviewRepository.formatOrderSummary(order);
                h.summary.setText(summary);
                bindStars(h.starsRow, ctx, review.rating, false);
                if (!review.tags.isEmpty()) {
                    h.selectedTags.setVisibility(View.VISIBLE);
                    h.selectedTags.setText(TextUtils.join(" \u00b7 ", review.tags));
                } else {
                    h.selectedTags.setVisibility(View.GONE);
                }
                if (!review.comment.isEmpty()) {
                    h.commentText.setVisibility(View.VISIBLE);
                    h.commentText.setText(review.comment);
                } else {
                    h.commentText.setVisibility(View.GONE);
                }
                h.actionBtn.setVisibility(View.GONE);
                h.beansRow.setVisibility(View.GONE);
                h.itemView.setOnClickListener(v -> showReviewDetailSheet(ctx, order, review, summary));
            }
        }

        private void bindThumbs(LinearLayout container, Context ctx, @Nullable Order order) {
            container.removeAllViews();
            if (order == null || order.items == null || order.items.isEmpty()) {
                container.setVisibility(View.GONE);
                return;
            }
            container.setVisibility(View.VISIBLE);
            int count = Math.min(3, order.items.size());
            int size = dp(ctx, 40);
            int gap = dp(ctx, 6);
            for (int i = 0; i < count; i++) {
                CartItem ci = order.items.get(i);
                ImageView img = new ImageView(ctx);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
                lp.setMarginEnd(i == count - 1 ? dp(ctx, 10) : gap);
                img.setLayoutParams(lp);
                img.setBackgroundResource(R.drawable.bg_order_btn_soft);
                img.setClipToOutline(true);
                img.setScaleType(ImageView.ScaleType.CENTER_CROP);
                ImageLoader.load(img, ci.product);
                container.addView(img);
            }
        }

        private void bindStars(LinearLayout row, Context ctx, int rating, boolean pending) {
            row.removeAllViews();
            int size = dp(ctx, 18);
            int gap = dp(ctx, 3);
            int pendingColor = ContextCompat.getColor(ctx, R.color.mm_review_star_pending);
            int onColor = ContextCompat.getColor(ctx, R.color.mm_review_star_on);
            int offColor = ContextCompat.getColor(ctx, R.color.mm_review_star_off);
            for (int i = 0; i < 5; i++) {
                ImageView star = new ImageView(ctx);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
                if (i < 4) lp.setMarginEnd(gap);
                star.setLayoutParams(lp);
                star.setImageResource(R.drawable.ic_star_filled);
                star.setColorFilter(pending ? pendingColor : (i < rating ? onColor : offColor));
                row.addView(star);
            }
        }

        @Override
        public int getItemCount() {
            return isPendingMode ? pendingItems.size() : doneItems.size();
        }

        private static void openOrderDetail(Context ctx, String orderId) {
            if (orderId == null || orderId.trim().isEmpty()) return;
            android.content.Intent intent = new android.content.Intent(ctx, OrderDetailActivity.class);
            intent.putExtra("orderId", orderId);
            ctx.startActivity(intent);
        }

        private void showReviewDetailSheet(Context ctx, @Nullable Order order, OrderReview review, String summary) {
            float dp = ctx.getResources().getDisplayMetrics().density;
            com.google.android.material.bottomsheet.BottomSheetDialog dialog =
                    new com.google.android.material.bottomsheet.BottomSheetDialog(ctx);
            LinearLayout root = new LinearLayout(ctx);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setBackgroundColor(ContextCompat.getColor(ctx, R.color.mm_home_card));
            int pad = Math.round(20 * dp);
            root.setPadding(pad, pad, pad, Math.round(24 * dp));

            TextView heading = new TextView(ctx);
            heading.setText("Chi tiết đánh giá");
            heading.setTextSize(18f);
            heading.setTypeface(FontUtils.beVietnamPro(ctx, 700));
            heading.setTextColor(ContextCompat.getColor(ctx, R.color.mm_home_title));
            root.addView(heading);

            TextView meta = new TextView(ctx);
            String author = formatOrdererTitle(ctx, order, review.orderId);
            String metaText = author + " \u00b7 " + review.orderId
                    + (review.createdAt != null && !review.createdAt.isEmpty() ? " \u00b7 " + review.createdAt : "");
            meta.setText(metaText);
            meta.setTextSize(13f);
            meta.setTextColor(ContextCompat.getColor(ctx, R.color.mm_home_muted));
            meta.setPadding(0, Math.round(6 * dp), 0, 0);
            root.addView(meta);

            if (summary != null && !summary.isEmpty()) {
                TextView itemsTv = new TextView(ctx);
                itemsTv.setText(summary);
                itemsTv.setTextSize(14f);
                itemsTv.setTypeface(FontUtils.beVietnamPro(ctx, 600));
                itemsTv.setTextColor(ContextCompat.getColor(ctx, R.color.mm_home_title));
                itemsTv.setPadding(0, Math.round(10 * dp), 0, 0);
                root.addView(itemsTv);
            }

            LinearLayout stars = new LinearLayout(ctx);
            stars.setOrientation(LinearLayout.HORIZONTAL);
            stars.setPadding(0, Math.round(10 * dp), 0, 0);
            bindStars(stars, ctx, review.rating, false);
            root.addView(stars);

            if (!review.tags.isEmpty()) {
                TextView tagsTv = new TextView(ctx);
                tagsTv.setText(TextUtils.join(" \u00b7 ", review.tags));
                tagsTv.setTextSize(13f);
                tagsTv.setTextColor(ContextCompat.getColor(ctx, R.color.mm_brown_accent));
                tagsTv.setPadding(0, Math.round(8 * dp), 0, 0);
                root.addView(tagsTv);
            }

            TextView commentTv = new TextView(ctx);
            commentTv.setText(!review.comment.isEmpty() ? review.comment : "Không có nhận xét thêm.");
            commentTv.setTextSize(14f);
            commentTv.setTextColor(ContextCompat.getColor(ctx,
                    !review.comment.isEmpty() ? R.color.mm_home_title : R.color.mm_home_muted));
            commentTv.setPadding(0, Math.round(8 * dp), 0, 0);
            root.addView(commentTv);

            com.google.android.material.button.MaterialButton orderBtn =
                    new com.google.android.material.button.MaterialButton(ctx);
            LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            btnLp.topMargin = Math.round(16 * dp);
            orderBtn.setLayoutParams(btnLp);
            orderBtn.setText("Xem chi tiết đơn hàng");
            orderBtn.setAllCaps(false);
            orderBtn.setCornerRadius(Math.round(12 * dp));
            orderBtn.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    ContextCompat.getColor(ctx, R.color.mm_brown_accent)));
            orderBtn.setTextColor(android.graphics.Color.WHITE);
            orderBtn.setOnClickListener(v -> {
                dialog.dismiss();
                openOrderDetail(ctx, review.orderId);
            });
            root.addView(orderBtn);

            dialog.setContentView(root);
            dialog.show();
        }

        private static String formatOrdererTitle(Context ctx, @Nullable Order order, String orderId) {
            String name = (order != null && order.receiverName != null) ? order.receiverName.trim() : "";
            if (name.isEmpty()) {
                String sessionName = com.coffeeshop.client.data.session.SessionManager.getName(ctx);
                if (sessionName != null) name = sessionName.trim();
            }
            if (!name.isEmpty()) return name;
            return orderId != null ? orderId : "";
        }

        private static int dp(Context ctx, int dp) {
            return Math.round(dp * ctx.getResources().getDisplayMetrics().density);
        }

        static class Holder extends RecyclerView.ViewHolder {
            final TextView orderId, date, summary, selectedTags, commentText, actionBtn;
            final LinearLayout thumbs, starsRow, beansRow;

            Holder(View v) {
                super(v);
                orderId = v.findViewById(R.id.reviewOrderId);
                date = v.findViewById(R.id.reviewOrderDate);
                thumbs = v.findViewById(R.id.reviewOrderThumbs);
                summary = v.findViewById(R.id.reviewOrderSummary);
                starsRow = v.findViewById(R.id.reviewStarsRow);
                selectedTags = v.findViewById(R.id.reviewSelectedTags);
                commentText = v.findViewById(R.id.reviewCommentText);
                actionBtn = v.findViewById(R.id.reviewActionBtn);
                beansRow = v.findViewById(R.id.reviewBeansRow);
            }
        }
    }
}
