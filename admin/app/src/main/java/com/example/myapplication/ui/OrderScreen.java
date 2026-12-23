package com.example.myapplication.ui;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.example.myapplication.R;
import com.example.myapplication.data.BackendApi;
import com.example.myapplication.model.Order;
import com.example.myapplication.model.Product;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class OrderScreen {
    private static final String FILTER_ACTIVE = "Cần xử lý";
    private static final String FILTER_PENDING = "Chờ xác nhận";
    private static final String FILTER_PREPARING = "Đang chuẩn bị";
    private static final String FILTER_COMPLETED = "Hoàn thành";
    private static final String FILTER_CANCELLED = "Đã hủy";
    private static final String FILTER_ALL = "Tất cả";
    private static final String FILTER_CONFIRMED = "Đã xác nhận";
    private static final String FILTER_DELIVERING = "Đang giao";
    private static final String FILTER_READY = "Sẵn sàng nhận";
    private static final List<String> FILTERS = Arrays.asList(FILTER_ACTIVE, FILTER_PENDING,
            FILTER_CONFIRMED, FILTER_PREPARING, FILTER_DELIVERING, FILTER_READY,
            FILTER_COMPLETED, FILTER_CANCELLED, FILTER_ALL);

    private final Activity activity;
    private final Navigator navigator;
    private final BackendApi backendApi;
    private List<Order> orders = new ArrayList<>();
    private List<Product> products = new ArrayList<>();
    private LinearLayout filters, orderList;
    private TextView subtitle;
    private EditText searchInput;
    private TextView clearSearch;
    private String selected = FILTER_ACTIVE;
    private String searchQuery = "";
    private final boolean todayOnly;
    private boolean loading = true;
    private int page = 0;
    private int totalPages = 1;
    private TextView pageLabel, previousPage, nextPage;
    private boolean locallyPaged;
    private String selectedDate;
    private TextView dateFilterButton;

    public OrderScreen(Activity activity, Navigator navigator, BackendApi backendApi) {
        this(activity, navigator, backendApi, false);
    }

    public OrderScreen(Activity activity, Navigator navigator, BackendApi backendApi, boolean todayOnly) {
        this(activity, navigator, backendApi, todayOnly, null);
    }

    public OrderScreen(Activity activity, Navigator navigator, BackendApi backendApi, String initialStatus) {
        this(activity, navigator, backendApi, false, initialStatus);
    }

    private OrderScreen(Activity activity, Navigator navigator, BackendApi backendApi,
                        boolean todayOnly, String initialStatus) {
        this.activity = activity;
        this.navigator = navigator;
        this.backendApi = backendApi;
        this.todayOnly = todayOnly;
        if (initialStatus != null) {
            if (initialStatus.startsWith("Ch\u1edd")) selected = FILTER_PENDING;
            else if (initialStatus.startsWith("\u0110ang")) selected = FILTER_PREPARING;
            else if (initialStatus.startsWith("Ho\u00e0n")) selected = FILTER_COMPLETED;
            else if (initialStatus.startsWith("\u0110\u00e3")) selected = FILTER_CANCELLED;
        }
    }

    public void show() {
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        OrderUi.applyBackground(scroll);
        LinearLayout root = OrderUi.column(activity);
        root.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 18),
                OrderUi.dp(activity, 20), OrderUi.dp(activity, 26));
        scroll.addView(root);

        LinearLayout header = OrderUi.row(activity);
        TextView back = OrderUi.text(activity, "‹", 32, OrderUi.INK, false);
        back.setGravity(Gravity.CENTER);
        back.setBackground(OrderUi.shape(Color.WHITE, OrderUi.dp(activity, 14)));
        header.addView(back, OrderUi.params(OrderUi.dp(activity, 44), OrderUi.dp(activity, 44)));
        back.setOnClickListener(v -> navigator.showDashboard());

        LinearLayout titleColumn = OrderUi.column(activity);
        titleColumn.addView(OrderUi.text(activity,
                todayOnly ? "Đơn hôm nay" : "Đơn hàng", 24, OrderUi.INK, true));
        subtitle = OrderUi.text(activity, "Đang tải đơn hàng...", 12, OrderUi.MUTED, false);
        LinearLayout.LayoutParams subParams = OrderUi.params(-1, -2);
        subParams.topMargin = OrderUi.dp(activity, 2);
        titleColumn.addView(subtitle, subParams);
        LinearLayout.LayoutParams titleParams = OrderUi.params(0, -2);
        titleParams.weight = 1;
        titleParams.leftMargin = OrderUi.dp(activity, 12);
        header.addView(titleColumn, titleParams);

        TextView refreshBtn = OrderUi.text(activity, "Làm mới", 12, OrderUi.COFFEE, true);
        refreshBtn.setPadding(OrderUi.dp(activity, 12), OrderUi.dp(activity, 8),
                OrderUi.dp(activity, 12), OrderUi.dp(activity, 8));
        refreshBtn.setBackground(OrderUi.shape(Color.WHITE, OrderUi.dp(activity, 14)));
        refreshBtn.setOnClickListener(v -> loadOrders());
        header.addView(refreshBtn);
        root.addView(header);

        // Search box
        LinearLayout searchBox = OrderUi.row(activity);
        searchBox.setBackgroundResource(R.drawable.input_bg);
        searchBox.setPadding(OrderUi.dp(activity, 14), 0, OrderUi.dp(activity, 8), 0);
        LinearLayout.LayoutParams searchBoxParams = OrderUi.params(-1, OrderUi.dp(activity, 46));
        searchBoxParams.topMargin = OrderUi.dp(activity, 14);
        root.addView(searchBox, searchBoxParams);

        searchInput = new EditText(activity);
        searchInput.setBackgroundColor(Color.TRANSPARENT);
        searchInput.setHint("Tìm mã đơn, khách hàng, SĐT hoặc món...");
        searchInput.setTextColor(OrderUi.INK);
        searchInput.setHintTextColor(OrderUi.MUTED);
        searchInput.setTextSize(14);
        searchInput.setSingleLine(true);
        searchBox.addView(searchInput, new LinearLayout.LayoutParams(0, -1, 1f));

        clearSearch = OrderUi.text(activity, "✕", 13, OrderUi.MUTED, true);
        clearSearch.setGravity(Gravity.CENTER);
        clearSearch.setVisibility(View.GONE);
        clearSearch.setOnClickListener(v -> searchInput.setText(""));
        searchBox.addView(clearSearch, OrderUi.params(OrderUi.dp(activity, 28), OrderUi.dp(activity, 28)));

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s.toString().trim().toLowerCase(Locale.ROOT);
                page = 0;
                clearSearch.setVisibility(searchQuery.isEmpty() ? View.GONE : View.VISIBLE);
                loadOrders();
            }
            @Override public void afterTextChanged(Editable s) { }
        });

        HorizontalScrollView horizontal = new HorizontalScrollView(activity);
        horizontal.setHorizontalScrollBarEnabled(false);
        filters = OrderUi.row(activity);
        LinearLayout.LayoutParams filterParams = OrderUi.params(-2, -2);
        filterParams.topMargin = OrderUi.dp(activity, 12);
        horizontal.addView(filters, filterParams);
        root.addView(horizontal);

        dateFilterButton = OrderUi.text(activity, "Chọn ngày", 12, OrderUi.COFFEE, true);
        dateFilterButton.setGravity(Gravity.CENTER);
        dateFilterButton.setPadding(OrderUi.dp(activity, 14), OrderUi.dp(activity, 9),
                OrderUi.dp(activity, 14), OrderUi.dp(activity, 9));
        dateFilterButton.setBackground(OrderUi.shape(Color.WHITE, OrderUi.dp(activity, 18)));
        LinearLayout.LayoutParams dateParams = OrderUi.params(-2, -2);
        dateParams.topMargin = OrderUi.dp(activity, 10);
        root.addView(dateFilterButton, dateParams);
        dateFilterButton.setOnClickListener(v -> {
            if (selectedDate == null) chooseDate();
            else new AlertDialog.Builder(activity).setItems(new String[]{"Đổi ngày", "Bỏ lọc ngày"}, (dialog, which) -> {
                if (which == 0) chooseDate();
                else {
                    selectedDate = null;
                    dateFilterButton.setText("Chọn ngày");
                    page = 0;
                    loadOrders();
                }
            }).show();
        });
        dateFilterButton.setOnLongClickListener(v -> {
            selectedDate = null;
            dateFilterButton.setText("Chọn ngày");
            page = 0;
            loadOrders();
            Toast.makeText(activity, "Đã bỏ lọc ngày.", Toast.LENGTH_SHORT).show();
            return true;
        });

        orderList = OrderUi.column(activity);
        LinearLayout.LayoutParams listParams = OrderUi.params(-1, -2);
        listParams.topMargin = OrderUi.dp(activity, 14);
        root.addView(orderList, listParams);

        LinearLayout paging = OrderUi.row(activity);
        LinearLayout.LayoutParams pagingParams = OrderUi.params(-1, -2);
        pagingParams.topMargin = OrderUi.dp(activity, 12);
        root.addView(paging, pagingParams);
        previousPage = OrderUi.text(activity, "‹ Trước", 13, OrderUi.COFFEE, true);
        nextPage = OrderUi.text(activity, "Sau ›", 13, OrderUi.COFFEE, true);
        pageLabel = OrderUi.text(activity, "Trang 1 / 1", 12, OrderUi.MUTED, false);
        previousPage.setPadding(OrderUi.dp(activity, 12), OrderUi.dp(activity, 10), OrderUi.dp(activity, 12), OrderUi.dp(activity, 10));
        nextPage.setPadding(OrderUi.dp(activity, 12), OrderUi.dp(activity, 10), OrderUi.dp(activity, 12), OrderUi.dp(activity, 10));
        paging.addView(previousPage);
        paging.addView(pageLabel, new LinearLayout.LayoutParams(0, -2, 1f));
        paging.addView(nextPage);
        previousPage.setOnClickListener(v -> { if (page > 0) { page--; loadOrders(); } });
        nextPage.setOnClickListener(v -> { if (page + 1 < totalPages) { page++; loadOrders(); } });
        activity.setContentView(scroll);

        renderFilters();
        renderOrders();
        loadOrders();

        backendApi.getProducts(new BackendApi.Callback<List<Product>>() {
            @Override public void onSuccess(List<Product> result) {
                products = result == null ? new ArrayList<>() : result;
                renderOrders();
            }
            @Override public void onError(BackendApi.ApiError error) { }
        });
    }

    private void loadOrders() {
        loading = true;
        if (subtitle != null) {
            subtitle.setText("Đang tải đơn hàng...");
            subtitle.setTextColor(OrderUi.MUTED);
        }
        String normalizedQuery = searchQuery.trim();
        if (normalizedQuery.regionMatches(true, 0, "MM-", 0, 3)) {
            locallyPaged = true;
            backendApi.getAdminOrderByCode(normalizedQuery.toUpperCase(Locale.ROOT), new BackendApi.Callback<Order>() {
                @Override public void onSuccess(Order result) {
                    loading = false;
                    orders = new ArrayList<>();
                    if (result != null) orders.add(result);
                    totalPages = 1; page = 0;
                    updateSubtitle(); renderFilters(); renderOrders();
                }
                @Override public void onError(BackendApi.ApiError error) {
                    loading = false; orders = new ArrayList<>(); totalPages = 1; page = 0;
                    updateSubtitle(); renderOrders();
                }
            });
            return;
        }
        if (FILTER_ACTIVE.equals(selected) || !searchQuery.isEmpty()) {
            locallyPaged = true;
            backendApi.getAdminOrders(new BackendApi.Callback<List<Order>>() {
                @Override public void onSuccess(List<Order> result) {
                    loading = false;
                    orders = result == null ? new ArrayList<>() : result;
                    updateSubtitle();
                    renderFilters();
                    renderOrders();
                }
                @Override public void onError(BackendApi.ApiError error) {
                    loading = false;
                    if (subtitle != null) { subtitle.setText("Không tải được đơn: " + error.message); subtitle.setTextColor(Color.rgb(160, 54, 48)); }
                    renderOrders();
                }
            });
            return;
        }
        locallyPaged = false;
        String backendStatus = statusCodeForFilter(selected);
        String date = selectedDate != null ? selectedDate
                : todayOnly ? java.time.LocalDate.now().toString() : null;
        backendApi.getAdminOrdersPage(backendStatus, date, date, page, 50, "createdAt", "desc",
                new BackendApi.Callback<BackendApi.OrderPage>() {
            @Override public void onSuccess(BackendApi.OrderPage result) {
                loading = false;
                orders = result == null ? new ArrayList<>() : result.orders;
                totalPages = result == null ? 1 : Math.max(1, result.totalPages);
                if (page >= totalPages) page = totalPages - 1;
                if (pageLabel != null) pageLabel.setText("Trang " + (page + 1) + " / " + totalPages);
                updatePageButtons();
                updateSubtitle();
                renderFilters();
                renderOrders();
            }

            @Override public void onError(BackendApi.ApiError error) {
                loading = false;
                updatePageButtons();
                if (subtitle != null) {
                    subtitle.setText("Không tải được đơn: " + error.message);
                    subtitle.setTextColor(Color.rgb(160, 54, 48));
                }
                renderOrders();
            }
        });
    }

    private void updatePageButtons() {
        if (previousPage != null) previousPage.setEnabled(!loading && page > 0);
        if (nextPage != null) nextPage.setEnabled(!loading && page + 1 < totalPages);
    }

    private void chooseDate() {
        java.util.Calendar calendar = java.util.Calendar.getInstance();
        if (selectedDate != null) {
            try {
                java.time.LocalDate date = java.time.LocalDate.parse(selectedDate);
                calendar.set(date.getYear(), date.getMonthValue() - 1, date.getDayOfMonth());
            } catch (RuntimeException ignored) { }
        }
        new android.app.DatePickerDialog(activity, (picker, year, month, day) -> {
            selectedDate = String.format(Locale.ROOT, "%04d-%02d-%02d", year, month + 1, day);
            dateFilterButton.setText("Ngày " + String.format(Locale.ROOT, "%02d/%02d/%04d", day, month + 1, year));
            page = 0;
            loadOrders();
        }, calendar.get(java.util.Calendar.YEAR), calendar.get(java.util.Calendar.MONTH),
                calendar.get(java.util.Calendar.DAY_OF_MONTH)).show();
    }

    private String statusCodeForFilter(String filter) {
        if (FILTER_PENDING.equals(filter)) return "PENDING";
        if (FILTER_CONFIRMED.equals(filter)) return "CONFIRMED";
        if (FILTER_PREPARING.equals(filter)) return "PREPARING";
        if (FILTER_DELIVERING.equals(filter)) return "DELIVERING";
        if (FILTER_READY.equals(filter)) return "READY";
        if (FILTER_COMPLETED.equals(filter)) return "COMPLETED";
        if (FILTER_CANCELLED.equals(filter)) return "CANCELLED";
        return null;
    }

    private void updateSubtitle() {
        if (subtitle == null) return;
        int activeCount = countForFilter(FILTER_ACTIVE);
        int totalCount = visibleOrders().size();
        subtitle.setTextColor(OrderUi.MUTED);
        subtitle.setText(activeCount > 0
                ? activeCount + " đơn cần xử lý  ·  " + totalCount + " tổng đơn"
                : totalCount + " đơn hàng");
    }

    private int countForFilter(String filter) {
        int count = 0;
        for (Order order : visibleOrders()) {
            if (matchesFilter(order, filter)) count++;
        }
        return count;
    }

    private boolean matchesFilter(Order order, String filter) {
        if (FILTER_ALL.equals(filter)) return true;
        if (FILTER_ACTIVE.equals(filter)) {
            return FILTER_PENDING.equals(order.status)
                    || "Đã xác nhận".equals(order.status)
                    || FILTER_PREPARING.equals(order.status)
                    || "Đang giao".equals(order.status)
                    || "Sẵn sàng nhận".equals(order.status);
        }
        return filter.equals(order.status);
    }

    private boolean matchesQuery(Order order) {
        if (searchQuery.isEmpty()) return true;
        if (order.getDisplayCode().toLowerCase(Locale.ROOT).contains(searchQuery)) return true;
        if (order.id != null && order.id.toLowerCase(Locale.ROOT).contains(searchQuery)) return true;
        if (order.orderCode != null && order.orderCode.toLowerCase(Locale.ROOT).contains(searchQuery)) return true;
        if (order.customerEmail != null && order.customerEmail.toLowerCase(Locale.ROOT).contains(searchQuery)) return true;
        if (order.customer != null && order.customer.toLowerCase(Locale.ROOT).contains(searchQuery)) return true;
        if (order.phone != null && order.phone.toLowerCase(Locale.ROOT).contains(searchQuery)) return true;
        for (Order.Item item : order.items) {
            if (item.name != null && item.name.toLowerCase(Locale.ROOT).contains(searchQuery)) return true;
        }
        return false;
    }

    private void renderFilters() {
        if (filters == null) return;
        filters.removeAllViews();
        for (String filter : FILTERS) {
            boolean isSelected = filter.equals(selected);
            int count = countForFilter(filter);
            String label = loading ? filter : filter + " (" + count + ")";
            TextView chip = OrderUi.text(activity, label, 12,
                    isSelected ? Color.WHITE : OrderUi.INK, isSelected);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(OrderUi.dp(activity, 14), OrderUi.dp(activity, 9),
                    OrderUi.dp(activity, 14), OrderUi.dp(activity, 9));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(isSelected ? OrderUi.COFFEE : Color.WHITE);
            bg.setCornerRadius(OrderUi.dp(activity, 20));
            if (!isSelected) {
                bg.setStroke(OrderUi.dp(activity, 1), Color.rgb(236, 226, 216));
            }
            chip.setBackground(bg);
            LinearLayout.LayoutParams p = OrderUi.params(-2, -2);
            p.rightMargin = OrderUi.dp(activity, 8);
            filters.addView(chip, p);
            chip.setOnClickListener(v -> {
                selected = filter;
                page = 0;
                renderFilters();
                renderOrders();
                loadOrders();
            });
        }
    }

    private void renderOrders() {
        if (orderList == null) return;
        orderList.removeAllViews();
        List<Order> visible = new ArrayList<>();
        for (Order order : visibleOrders()) {
            if (matchesFilter(order, selected) && matchesQuery(order)) {
                visible.add(order);
            }
        }
        if (FILTER_ACTIVE.equals(selected) || FILTER_PENDING.equals(selected)
                || FILTER_PREPARING.equals(selected)) {
            visible.sort((first, second) -> {
                String firstTime = first.dateTime == null ? "9999" : first.dateTime;
                String secondTime = second.dateTime == null ? "9999" : second.dateTime;
                return firstTime.compareTo(secondTime);
            });
        } else {
            visible.sort((first, second) -> {
                String firstTime = first.dateTime == null ? "" : first.dateTime;
                String secondTime = second.dateTime == null ? "" : second.dateTime;
                return secondTime.compareTo(firstTime);
            });
        }

        if (locallyPaged) {
            int count = visible.size();
            totalPages = Math.max(1, (count + 49) / 50);
            if (page >= totalPages) page = totalPages - 1;
            int from = Math.min(page * 50, count);
            int to = Math.min(from + 50, count);
            visible = new ArrayList<>(visible.subList(from, to));
        }
        if (pageLabel != null) pageLabel.setText("Trang " + (page + 1) + " / " + totalPages);
        updatePageButtons();

        for (Order order : visible) {
            LinearLayout card = OrderUi.card(activity);

            LinearLayout top = OrderUi.row(activity);
            TextView id = OrderUi.text(activity, order.getDisplayCode(), 16, OrderUi.INK, true);
            LinearLayout.LayoutParams idParams = OrderUi.params(0, -2);
            idParams.weight = 1;
            top.addView(id, idParams);
            top.addView(OrderUi.badge(activity, order.status));
            card.addView(top);

            LinearLayout meta = OrderUi.row(activity);
            TextView date = OrderUi.text(activity, OrderUi.formatDateTime(order.dateTime),
                    12, OrderUi.MUTED, false);
            meta.addView(date);
            if (order.fulfillment != null && !order.fulfillment.trim().isEmpty()) {
                TextView fulfillment = OrderUi.text(activity,
                        "  •  " + order.fulfillment.trim(), 12, OrderUi.MUTED, false);
                meta.addView(fulfillment);
            }
            LinearLayout.LayoutParams metaParams = OrderUi.params(-1, -2);
            metaParams.topMargin = OrderUi.dp(activity, 3);
            card.addView(meta, metaParams);

            ViewDivider.add(card);

            int shownItems = Math.min(2, order.items.size());
            for (int itemIndex = 0; itemIndex < shownItems; itemIndex++) {
                Order.Item item = order.items.get(itemIndex);
                LinearLayout itemRow = OrderUi.row(activity);
                ImageView image = new ImageView(activity);
                image.setBackgroundResource(R.drawable.product_placeholder);
                image.setClipToOutline(true);
                image.setScaleType(ImageView.ScaleType.CENTER_CROP);
                ProductImageLoader.load(image, findProductImage(item.name));
                itemRow.addView(image, OrderUi.params(OrderUi.dp(activity, 40), OrderUi.dp(activity, 40)));
                TextView itemName = OrderUi.text(activity, item.name, 14, OrderUi.INK, true);
                itemName.setMaxLines(1);
                itemName.setEllipsize(android.text.TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams itemNameParams = OrderUi.params(0, -2);
                itemNameParams.weight = 1;
                itemNameParams.leftMargin = OrderUi.dp(activity, 12);
                itemNameParams.rightMargin = OrderUi.dp(activity, 8);
                itemRow.addView(itemName, itemNameParams);
                itemRow.addView(OrderUi.text(activity, "x" + item.quantity, 14, OrderUi.INK, true));
                LinearLayout.LayoutParams itemParams = OrderUi.params(-1, -2);
                if (itemIndex > 0) itemParams.topMargin = OrderUi.dp(activity, 8);
                card.addView(itemRow, itemParams);
            }
            if (order.items.size() > shownItems) {
                TextView more = OrderUi.text(activity,
                        "+ " + (order.items.size() - shownItems) + " món khác",
                        12, OrderUi.MUTED, false);
                LinearLayout.LayoutParams moreParams = OrderUi.params(-1, -2);
                moreParams.topMargin = OrderUi.dp(activity, 6);
                card.addView(more, moreParams);
            }

            if (order.note != null && !order.note.trim().isEmpty()) {
                TextView noteView = OrderUi.text(activity, "Ghi chú: " + order.note.trim(),
                        12, Color.rgb(143, 94, 0), true);
                noteView.setPadding(OrderUi.dp(activity, 10), OrderUi.dp(activity, 6),
                        OrderUi.dp(activity, 10), OrderUi.dp(activity, 6));
                noteView.setBackground(OrderUi.shape(Color.rgb(255, 246, 224), OrderUi.dp(activity, 10)));
                LinearLayout.LayoutParams noteParams = OrderUi.params(-1, -2);
                noteParams.topMargin = OrderUi.dp(activity, 8);
                card.addView(noteView, noteParams);
            }

            ViewDivider.add(card);
            LinearLayout bottom = OrderUi.row(activity);
            TextView totalLabel = OrderUi.text(activity, "Tổng tiền", 14, OrderUi.INK, false);
            LinearLayout.LayoutParams totalLabelParams = OrderUi.params(0, -2);
            totalLabelParams.weight = 1;
            bottom.addView(totalLabel, totalLabelParams);
            bottom.addView(OrderUi.text(activity, OrderUi.money(order.getTotal()), 17,
                    OrderUi.COFFEE, true));
            card.addView(bottom);

            ViewDivider.add(card);
            TextView details = OrderUi.text(activity, "Xem chi tiết  ›", 13, OrderUi.COFFEE, true);
            details.setGravity(Gravity.CENTER);
            details.setPadding(0, OrderUi.dp(activity, 6), 0, OrderUi.dp(activity, 6));
            details.setClickable(true);
            details.setFocusable(true);
            details.setOnClickListener(v -> navigator.showOrderDetail(order));
            card.addView(details, OrderUi.params(-1, -2));

            LinearLayout.LayoutParams p = OrderUi.params(-1, -2);
            p.bottomMargin = OrderUi.dp(activity, 12);
            orderList.addView(card, p);
        }

        if (visible.isEmpty()) {
            TextView empty = OrderUi.text(activity,
                    loading ? "Đang tải danh sách đơn..."
                            : !searchQuery.isEmpty() ? "Không tìm thấy đơn hàng phù hợp."
                            : todayOnly && visibleOrders().isEmpty() ? "Hôm nay chưa có đơn hàng."
                            : orders.isEmpty() ? "Chưa có đơn hàng trên backend."
                            : "Không có đơn hàng ở trạng thái này.",
                    14, OrderUi.MUTED, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(OrderUi.dp(activity, 16), OrderUi.dp(activity, 36),
                    OrderUi.dp(activity, 16), OrderUi.dp(activity, 36));
            empty.setBackground(OrderUi.shape(Color.WHITE, OrderUi.dp(activity, 16)));
            orderList.addView(empty, OrderUi.params(-1, -2));
        }
    }

    private void confirmQuickStatus(Order order, String apiStatus, String actionLabel) {
        String message = "Chuyển đơn " + order.getDisplayCode() + " sang \""
                + ("PREPARING".equals(apiStatus) ? FILTER_PREPARING : FILTER_COMPLETED) + "\"?";
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(actionLabel)
                .setMessage(message)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xác nhận", (d, which) ->
                        backendApi.updateOrderStatus(parseOrderId(order.id), apiStatus,
                                new BackendApi.Callback<String>() {
                                    @Override public void onSuccess(String result) {
                                        Toast.makeText(activity, "Đã cập nhật đơn " + order.getDisplayCode(),
                                                Toast.LENGTH_SHORT).show();
                                        loadOrders();
                                    }

                                    @Override public void onError(BackendApi.ApiError error) {
                                        Toast.makeText(activity, "Lỗi cập nhật: " + error.message,
                                                Toast.LENGTH_LONG).show();
                                    }
                                }))
                .create();
        dialog.setOnShowListener(ignored -> {
            AdminDialogs.applyRoundedWindow(activity, dialog);
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(OrderUi.MUTED);
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(
                    "COMPLETED".equals(apiStatus) ? Color.rgb(39, 112, 65) : OrderUi.COFFEE);
        });
        dialog.show();
    }

    private long parseOrderId(String id) {
        return Long.parseLong(id.replace("#", "").trim());
    }

    private String findProductImage(String name) {
        for (Product product : products) {
            if (product.name != null && product.name.equalsIgnoreCase(name)) return product.imageUri;
        }
        return null;
    }

    private static final class ViewDivider {
        static void add(LinearLayout parent) {
            View divider = new View(parent.getContext());
            divider.setBackgroundColor(Color.rgb(240, 232, 225));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    -1, UiUtils.dp(parent.getContext(), 1));
            params.topMargin = UiUtils.dp(parent.getContext(), 10);
            params.bottomMargin = UiUtils.dp(parent.getContext(), 10);
            parent.addView(divider, params);
        }
    }

    private List<Order> visibleOrders() {
        String date = selectedDate;
        if (date == null && todayOnly) date = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new java.util.Date());
        if (date == null) return orders;
        List<Order> result = new ArrayList<>();
        for (Order order : orders) {
            if (order.dateTime != null && order.dateTime.startsWith(date)) result.add(order);
        }
        return result;
    }
}
