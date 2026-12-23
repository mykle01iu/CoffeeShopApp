package com.coffeeshop.client.ui.home;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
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
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.RemoteNotificationRepository;
import com.coffeeshop.client.data.NotificationDateHelper;
import com.coffeeshop.client.data.NotificationRepository;
import com.coffeeshop.client.data.OrderRepository;
import com.coffeeshop.client.model.AppNotification;
import com.coffeeshop.client.model.NotificationType;
import com.coffeeshop.client.ui.common.FontUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Màn Thông báo (nhóm theo ngày giờ VN, lọc theo loại, phân trang). */
public class NotificationActivity extends AppCompatActivity {

    private NotificationRepository repo;
    private NotificationType selectedType = null;
    private int currentPage = 0;
    private boolean hasMore = true;
    private final List<AppNotification> loadedItems = new ArrayList<>();

    private TextView chipAll, chipOrder, chipPromo, chipTier, markAllBtn;
    private SwipeRefreshLayout swipeRefresh;
    private RecyclerView recyclerView;
    private View emptyView;
    private GroupAdapter adapter;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        WindowInsetsControllerCompat ctrl = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        ctrl.setAppearanceLightStatusBars(true);

        setContentView(R.layout.activity_notification);
        FontUtils.applyInter(findViewById(android.R.id.content));

        View topBar = findViewById(R.id.notifTopBar);
        recyclerView = findViewById(R.id.notifRecyclerView);
        swipeRefresh = findViewById(R.id.notifSwipeRefresh);
        emptyView = findViewById(R.id.notifEmptyView);
        markAllBtn = findViewById(R.id.notifMarkAllBtn);
        chipAll = findViewById(R.id.notifChipAll);
        chipOrder = findViewById(R.id.notifChipOrder);
        chipPromo = findViewById(R.id.notifChipPromo);
        chipTier = findViewById(R.id.notifChipTier);

        int initTop = topBar.getPaddingTop();
        int initBottom = recyclerView.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.notifRoot), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            topBar.setPadding(topBar.getPaddingLeft(), initTop + bars.top,
                    topBar.getPaddingRight(), topBar.getPaddingBottom());
            recyclerView.setPadding(recyclerView.getPaddingLeft(), recyclerView.getPaddingTop(),
                    recyclerView.getPaddingRight(), initBottom + bars.bottom);
            return insets;
        });

        findViewById(R.id.notifBackBtn).setOnClickListener(v -> finish());

        repo = new RemoteNotificationRepository(this);
        adapter = new GroupAdapter(n -> {
            repo.markRead(n.id);
            reloadFirstPage();
            navigateByLink(n.link);
        });

        LinearLayoutManager lm = new LinearLayoutManager(this);
        recyclerView.setLayoutManager(lm);
        recyclerView.setAdapter(adapter);
        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy > 0 && hasMore && lm.findLastVisibleItemPosition() >= adapter.getItemCount() - 1) {
                    loadNextPage();
                }
            }
        });

        swipeRefresh.setColorSchemeResources(R.color.mm_brown_accent);
        swipeRefresh.setOnRefreshListener(() -> {
            syncNotifications();
        });

        markAllBtn.setOnClickListener(v -> {
            repo.markAllRead();
            reloadFirstPage();
        });

        chipAll.setOnClickListener(v -> selectFilter(null));
        chipOrder.setOnClickListener(v -> selectFilter(NotificationType.ORDER));
        chipPromo.setOnClickListener(v -> selectFilter(NotificationType.PROMO));
        chipTier.setOnClickListener(v -> selectFilter(NotificationType.TIER));

        selectFilter(null);
        syncNotifications();
    }

    private void syncNotifications() {
        if (repo instanceof RemoteNotificationRepository) {
            ((RemoteNotificationRepository) repo).syncFromServer(new RemoteNotificationRepository.SyncCallback() {
                @Override
                public void onSynced() {
                    runOnUiThread(() -> {
                        swipeRefresh.setRefreshing(false);
                        reloadFirstPage();
                    });
                }

                @Override
                public void onError(String message) {
                    runOnUiThread(() -> {
                        swipeRefresh.setRefreshing(false);
                        reloadFirstPage();
                        if (message != null && !message.trim().isEmpty()) {
                            com.coffeeshop.client.ui.common.Snack.show(
                                    findViewById(android.R.id.content), message,
                                    com.google.android.material.snackbar.Snackbar.LENGTH_LONG)
                                    .setAction(R.string.state_retry, v -> syncNotifications())
                                    .show();
                        }
                    });
                }
            });
        } else {
            swipeRefresh.setRefreshing(false);
        }
    }

    private void selectFilter(@Nullable NotificationType type) {
        selectedType = type;
        updateChip(chipAll, type == null);
        updateChip(chipOrder, type == NotificationType.ORDER);
        updateChip(chipPromo, type == NotificationType.PROMO);
        updateChip(chipTier, type == NotificationType.TIER);
        reloadFirstPage();
    }

    private void updateChip(TextView chip, boolean selected) {
        chip.setBackgroundResource(selected ? R.drawable.bg_order_chip_on : R.drawable.bg_order_chip_off);
        chip.setTextColor(ContextCompat.getColor(
                this, selected ? R.color.mm_brown_card : R.color.mm_brown_nav_inactive));
    }

    private void reloadFirstPage() {
        currentPage = 0;
        hasMore = true;
        loadedItems.clear();
        loadNextPage();
        markAllBtn.setVisibility(repo.getUnreadCount() > 0 ? View.VISIBLE : View.GONE);
    }

    private void loadNextPage() {
        List<AppNotification> pageItems = repo.getNotifications(currentPage, selectedType);
        if (pageItems.size() < RemoteNotificationRepository.PAGE_SIZE) {
            hasMore = false;
        }
        loadedItems.addAll(pageItems);
        currentPage++;
        renderGroups();
    }

    private void renderGroups() {
        if (loadedItems.isEmpty()) {
            recyclerView.setVisibility(View.GONE);
            emptyView.setVisibility(View.VISIBLE);
            adapter.submit(new ArrayList<>());
            return;
        }
        recyclerView.setVisibility(View.VISIBLE);
        emptyView.setVisibility(View.GONE);

        long now = System.currentTimeMillis();
        List<AppNotification> today = new ArrayList<>();
        List<AppNotification> yesterday = new ArrayList<>();
        List<AppNotification> earlier = new ArrayList<>();
        for (AppNotification n : loadedItems) {
            NotificationDateHelper.DateGroup g = NotificationDateHelper.groupOf(n.createdAt, now);
            if (g == NotificationDateHelper.DateGroup.TODAY) today.add(n);
            else if (g == NotificationDateHelper.DateGroup.YESTERDAY) yesterday.add(n);
            else earlier.add(n);
        }
        List<GroupSection> sections = new ArrayList<>();
        if (!today.isEmpty()) sections.add(new GroupSection("Hôm nay", today, now));
        if (!yesterday.isEmpty()) sections.add(new GroupSection("Hôm qua", yesterday, now));
        if (!earlier.isEmpty()) sections.add(new GroupSection("Trước đó", earlier, now));
        adapter.submit(sections);
    }

    private void navigateByLink(String link) {
        if (link == null || link.trim().isEmpty() || "home".equals(link)) {
            Intent intent = new Intent(this, HomeActivity.class);
            intent.putExtra(HomeActivity.EXTRA_OPEN_HOME, true);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
            return;
        }
        if (link.startsWith("order/")) {
            String rawId = link.substring("order/".length()).trim();
            String padded = rawId.startsWith("#") ? rawId : ("#0000" + rawId);
            if (rawId.length() >= 6 && !rawId.startsWith("#")) padded = "#" + rawId;
            Intent intent = new Intent(this, OrderDetailActivity.class);
            intent.putExtra("orderId", padded);
            intent.putExtra("orderBackendId", OrderRepository.getBackendId(padded));
            startActivity(intent);
            return;
        }
        if ("deals".equals(link)) {
            Intent intent = new Intent(this, HomeActivity.class);
            intent.putExtra(HomeActivity.EXTRA_OPEN_DEALS, true);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
            return;
        }
        if ("tiers".equals(link)) {
            startActivity(new Intent(this, TierActivity.class));
        }
    }

    private static class GroupSection {
        final String title;
        final List<AppNotification> items;
        final long nowMs;

        GroupSection(String title, List<AppNotification> items, long nowMs) {
            this.title = title;
            this.items = items;
            this.nowMs = nowMs;
        }
    }

    private static class GroupAdapter extends RecyclerView.Adapter<GroupAdapter.Holder> {
        interface OnRowClick { void onClick(AppNotification n); }

        private final List<GroupSection> sections = new ArrayList<>();
        private final OnRowClick listener;

        GroupAdapter(OnRowClick listener) { this.listener = listener; }

        void submit(List<GroupSection> list) {
            sections.clear();
            if (list != null) sections.addAll(list);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_notification_group, parent, false);
            return new Holder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            GroupSection section = sections.get(position);
            if (section.title == null || section.title.isEmpty()) {
                h.title.setVisibility(View.GONE);
            } else {
                h.title.setVisibility(View.VISIBLE);
                h.title.setText(section.title);
            }
            h.card.removeAllViews();
            h.card.setClipToOutline(true);

            LayoutInflater inf = LayoutInflater.from(h.itemView.getContext());
            int dividerColor = ContextCompat.getColor(h.itemView.getContext(), R.color.mm_brown_border);
            int unreadBg = ContextCompat.getColor(h.itemView.getContext(), R.color.mm_notif_unread_bg);

            for (int i = 0; i < section.items.size(); i++) {
                AppNotification n = section.items.get(i);
                View row = inf.inflate(R.layout.item_notification_row, h.card, false);
                FontUtils.applyInter(row);

                row.setBackgroundColor(n.read ? Color.TRANSPARENT : unreadBg);
                View iconBox = row.findViewById(R.id.notifIconBox);
                iconBox.setBackgroundResource(n.read
                        ? R.drawable.bg_notif_icon_read
                        : R.drawable.bg_notif_icon_unread);

                ImageView icon = row.findViewById(R.id.notifIcon);
                icon.setImageResource(iconResFor(n.type));

                TextView rowTitle = row.findViewById(R.id.notifRowTitle);
                rowTitle.setText(n.title);
                rowTitle.setTypeface(FontUtils.beVietnamPro(
                        h.itemView.getContext(), n.read ? 400 : 700),
                        n.read ? Typeface.NORMAL : Typeface.BOLD);

                ((TextView) row.findViewById(R.id.notifRowBody)).setText(n.body);
                ((TextView) row.findViewById(R.id.notifRowTime))
                        .setText(NotificationDateHelper.formatTime(n.createdAt, section.nowMs));

                row.findViewById(R.id.notifUnreadDot)
                        .setVisibility(n.read ? View.GONE : View.VISIBLE);

                row.setOnClickListener(v -> { if (listener != null) listener.onClick(n); });
                h.card.addView(row);

                if (i < section.items.size() - 1) {
                    View div = new View(h.itemView.getContext());
                    div.setLayoutParams(new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            Math.max(1, Math.round(h.itemView.getContext().getResources().getDisplayMetrics().density))));
                    div.setBackgroundColor(dividerColor);
                    h.card.addView(div);
                }
            }
        }

        private static int iconResFor(NotificationType type) {
            if (type == NotificationType.ORDER) return R.drawable.ic_notif_delivery;
            if (type == NotificationType.PROMO) return R.drawable.ic_nav_voucher_line;
            if (type == NotificationType.TIER) return R.drawable.ic_notif_leaf;
            return R.drawable.ic_nav_cup_line;
        }

        @Override
        public int getItemCount() { return sections.size(); }

        static class Holder extends RecyclerView.ViewHolder {
            final TextView title;
            final LinearLayout card;

            Holder(View v) {
                super(v);
                title = v.findViewById(R.id.notifGroupTitle);
                card = v.findViewById(R.id.notifGroupCard);
            }
        }
    }
}
