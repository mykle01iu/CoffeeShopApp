package com.example.myapplication.ui;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import com.example.myapplication.R;
import com.example.myapplication.data.BackendApi;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Admin voucher campaign management. */
public final class VoucherManagementScreen {
    private static final String[] VOUCHER_TYPE_CODES = {"PERCENT", "FIXED", "FREESHIP", "FREE_ITEM"};
    private static final String[] VOUCHER_TYPE_LABELS = {
            "Phần trăm", "Số tiền cố định", "Miễn phí ship", "Tặng sản phẩm"
    };
    private final Activity activity;
    private final Navigator navigator;
    private final BackendApi api;
    private LinearLayout list;
    private LinearLayout stats;
    private String search = "";
    private int filterMode;
    private final List<TextView> filters = new ArrayList<>();
    private int generation;

    public VoucherManagementScreen(Activity activity, Navigator navigator, BackendApi api) {
        this.activity = activity; this.navigator = navigator; this.api = api;
    }

    public void show() {
        navigator.clearSubScreenBack();
        LinearLayout root = OrderUi.column(activity); OrderUi.applyBackground(root);
        LinearLayout header = OrderUi.row(activity);
        header.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 18),
                OrderUi.dp(activity, 20), OrderUi.dp(activity, 12));
        TextView back = OrderUi.text(activity, "‹", 32, OrderUi.INK, false);
        back.setGravity(Gravity.CENTER); back.setBackground(OrderUi.shape(Color.WHITE, OrderUi.dp(activity, 14)));
        header.addView(back, OrderUi.params(OrderUi.dp(activity, 44), OrderUi.dp(activity, 44)));
        UiMotion.attachPressFeedback(back, 0.92f);
        back.setOnClickListener(v -> {
            AdminTabBar.setNextTransition(activity, UiMotion.TransitionType.POP);
            navigator.showMore();
        });
        TextView title = OrderUi.text(activity, "Quản lý voucher", 20, OrderUi.INK, true);
        LinearLayout.LayoutParams titleParams = OrderUi.params(0, -2); titleParams.weight = 1;
        titleParams.leftMargin = OrderUi.dp(activity, 12); header.addView(title, titleParams);
        TextView add = OrderUi.text(activity, "+ Tạo mới", 13, OrderUi.COFFEE, true);
        add.setGravity(Gravity.CENTER); add.setPadding(OrderUi.dp(activity, 13), 0, OrderUi.dp(activity, 13), 0);
        add.setBackground(OrderUi.shape(Color.rgb(243, 232, 216), OrderUi.dp(activity, 14)));
        header.addView(add, OrderUi.params(-2, OrderUi.dp(activity, 44)));
        UiMotion.attachPressFeedback(add, 0.94f);
        add.setOnClickListener(v -> showForm(null));
        root.addView(header);

        TextView intro = OrderUi.text(activity, "Tạo ưu đãi, xem lịch sử và tặng voucher cho thành viên.",
                12, OrderUi.MUTED, false);
        LinearLayout.LayoutParams introParams = OrderUi.params(-1, -2);
        introParams.setMargins(OrderUi.dp(activity, 20), 0, OrderUi.dp(activity, 20), OrderUi.dp(activity, 12));
        root.addView(intro, introParams);
        stats = OrderUi.row(activity);
        stats.setPadding(OrderUi.dp(activity, 20), 0, OrderUi.dp(activity, 20), OrderUi.dp(activity, 12));
        root.addView(stats);
        EditText searchInput = new EditText(activity); searchInput.setSingleLine(true);
        searchInput.setTextSize(14); searchInput.setTextColor(OrderUi.INK); searchInput.setHintTextColor(OrderUi.MUTED);
        searchInput.setHint("Tìm theo mã hoặc tên voucher"); searchInput.setPadding(OrderUi.dp(activity, 14), 0,
                OrderUi.dp(activity, 14), 0); searchInput.setBackground(OrderUi.shape(Color.WHITE, OrderUi.dp(activity, 13)));
        LinearLayout.LayoutParams searchParams = OrderUi.params(-1, OrderUi.dp(activity, 48));
        searchParams.setMargins(OrderUi.dp(activity, 20), 0, OrderUi.dp(activity, 20), OrderUi.dp(activity, 10));
        root.addView(searchInput, searchParams);
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { search = s.toString(); refresh(); }
            @Override public void afterTextChanged(Editable s) { }
        });
        LinearLayout filterRow = OrderUi.row(activity);
        filterRow.setPadding(OrderUi.dp(activity, 20), 0, OrderUi.dp(activity, 20), OrderUi.dp(activity, 10));
        root.addView(filterRow); filters.clear();
        addFilter(filterRow, "Tất cả", 0); addFilter(filterRow, "Đang chạy", 1); addFilter(filterRow, "Hết hạn", 2);
        ScrollView scroll = new ScrollView(activity); scroll.setFillViewport(true);
        list = OrderUi.column(activity); list.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 2),
                OrderUi.dp(activity, 20), OrderUi.dp(activity, 22));
        scroll.addView(list); root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        AdminTabBar.setContent(activity, root); paintFilters(); refresh();
    }

    private void addFilter(LinearLayout row, String label, int value) {
        TextView chip = OrderUi.text(activity, label, 12, OrderUi.MUTED, true);
        chip.setGravity(Gravity.CENTER); chip.setPadding(OrderUi.dp(activity, 13), OrderUi.dp(activity, 9),
                OrderUi.dp(activity, 13), OrderUi.dp(activity, 9));
        LinearLayout.LayoutParams params = OrderUi.params(-2, -2); params.rightMargin = OrderUi.dp(activity, 7);
        row.addView(chip, params); filters.add(chip);
        UiMotion.attachPressFeedback(chip, 0.94f);
        chip.setOnClickListener(v -> {
            filterMode = value;
            paintFilters();
            UiMotion.pulseSelection(chip);
            refresh();
        });
    }

    private void paintFilters() {
        int[] values = {0, 1, 2};
        for (int i = 0; i < filters.size(); i++) {
            boolean selected = values[i] == filterMode;
            filters.get(i).setTextColor(selected ? Color.WHITE : OrderUi.MUTED);
            filters.get(i).setBackground(OrderUi.shape(selected ? OrderUi.COFFEE : Color.WHITE, OrderUi.dp(activity, 18)));
        }
    }

    private void refresh() {
        if (list == null) return;
        int request = ++generation;
        list.removeAllViews(); list.addView(OrderUi.text(activity, "Đang tải voucher...", 13, OrderUi.MUTED, false));
        api.getAdminVouchers(search, null, new BackendApi.Callback<List<BackendApi.AdminVoucher>>() {
            @Override public void onSuccess(List<BackendApi.AdminVoucher> vouchers) {
                if (list == null || request != generation) return;
                List<BackendApi.AdminVoucher> visible = new ArrayList<>();
                int runningCount = 0, expiredCount = 0;
                for (BackendApi.AdminVoucher voucher : vouchers) {
                    boolean ended = isExpired(voucher);
                    if (isRunning(voucher)) runningCount++;
                    if (ended) expiredCount++;
                    if (filterMode == 0 || (filterMode == 1 && isRunning(voucher))
                            || (filterMode == 2 && ended)) visible.add(voucher);
                }
                updateStats(vouchers.size(), runningCount, expiredCount);
                list.removeAllViews();
                if (visible.isEmpty()) {
                    TextView empty = OrderUi.text(activity, "Không tìm thấy voucher phù hợp.",
                            14, OrderUi.MUTED, false); empty.setPadding(0, OrderUi.dp(activity, 18), 0, 0); list.addView(empty); return;
                }
                for (BackendApi.AdminVoucher voucher : visible) addVoucherCard(voucher);
                UiMotion.animateChildrenStaggered(list, 6);
            }
            @Override public void onError(BackendApi.ApiError error) {
                if (request != generation || list == null) return;
                list.removeAllViews(); list.addView(OrderUi.text(activity, "Không tải được voucher: " + error.message,
                        13, Color.rgb(160, 54, 48), false));
            }
        });
    }

    private void updateStats(int total, int running, int expired) {
        if (stats == null) return;
        stats.removeAllViews();
        addStat("Đang chạy", String.valueOf(running), Color.rgb(39, 112, 65));
        addStat("Tổng voucher", String.valueOf(total), OrderUi.COFFEE);
        addStat("Hết hạn", String.valueOf(expired), OrderUi.MUTED);
    }

    private void addStat(String label, String value, int color) {
        LinearLayout card = OrderUi.column(activity);
        card.setPadding(OrderUi.dp(activity, 10), OrderUi.dp(activity, 10), OrderUi.dp(activity, 10), OrderUi.dp(activity, 10));
        card.setBackground(OrderUi.shape(Color.WHITE, OrderUi.dp(activity, 12)));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1);
        if (stats.getChildCount() > 0) params.leftMargin = OrderUi.dp(activity, 7);
        stats.addView(card, params);
        card.addView(OrderUi.text(activity, value, 17, color, true));
        TextView caption = OrderUi.text(activity, label, 10, OrderUi.MUTED, false);
        LinearLayout.LayoutParams cp = OrderUi.params(-1, -2); cp.topMargin = OrderUi.dp(activity, 2); card.addView(caption, cp);
    }

    private void addVoucherCard(BackendApi.AdminVoucher voucher) {
        LinearLayout card = OrderUi.card(activity);
        LinearLayout.LayoutParams cardParams = OrderUi.params(-1, -2); cardParams.bottomMargin = OrderUi.dp(activity, 10);
        list.addView(card, cardParams);
        LinearLayout top = OrderUi.row(activity);
        TextView code = OrderUi.text(activity, voucher.code, 14, OrderUi.COFFEE, true);
        code.setPadding(OrderUi.dp(activity, 10), OrderUi.dp(activity, 6), OrderUi.dp(activity, 10), OrderUi.dp(activity, 6));
        code.setBackground(OrderUi.shape(Color.rgb(247, 232, 216), OrderUi.dp(activity, 9))); top.addView(code);
        String voucherState = voucherState(voucher);
        boolean running = isRunning(voucher);
        TextView status = OrderUi.text(activity, voucherState.toUpperCase(new Locale("vi", "VN")), 10,
                running ? Color.rgb(39, 112, 65) : OrderUi.MUTED, true);
        LinearLayout.LayoutParams statusParams = OrderUi.params(-2, -2); statusParams.leftMargin = OrderUi.dp(activity, 9);
        top.addView(status, statusParams); card.addView(top);
        TextView name = OrderUi.text(activity, voucher.title, 16, OrderUi.INK, true);
        LinearLayout.LayoutParams np = OrderUi.params(-1, -2); np.topMargin = OrderUi.dp(activity, 10); card.addView(name, np);
        TextView offer = OrderUi.text(activity, benefit(voucher), 13, OrderUi.COFFEE, true);
        LinearLayout.LayoutParams op = OrderUi.params(-1, -2); op.topMargin = OrderUi.dp(activity, 4); card.addView(offer, op);
        String issueLimit = voucher.usageLimit == null ? "Không giới hạn" : String.valueOf(voucher.usageLimit);
        TextView usageCount = OrderUi.text(activity, "Đã sử dụng — / " + issueLimit, 11, OrderUi.MUTED, true);
        LinearLayout.LayoutParams usageParams = OrderUi.params(-1, -2); usageParams.topMargin = OrderUi.dp(activity, 6);
        card.addView(usageCount, usageParams);
        api.getVoucherUsage(voucher.id, new BackendApi.Callback<List<BackendApi.VoucherUsage>>() {
            @Override public void onSuccess(List<BackendApi.VoucherUsage> rows) {
                int used = 0;
                for (BackendApi.VoucherUsage row : rows) if ("USED".equalsIgnoreCase(row.status)) used++;
                usageCount.setText("Đã sử dụng " + used + " / " + issueLimit);
            }
            @Override public void onError(BackendApi.ApiError error) {
                usageCount.setText("Đã sử dụng — / " + issueLimit);
            }
        });
        TextView details = OrderUi.text(activity, "Đơn tối thiểu " + money(voucher.minOrder)
                + "  ·  HSD " + displayDate(voucher.endAt), 11, OrderUi.MUTED, false);
        LinearLayout.LayoutParams detailParams = OrderUi.params(-1, -2); detailParams.topMargin = OrderUi.dp(activity, 7);
        card.addView(details, detailParams);
        LinearLayout actions = OrderUi.row(activity); LinearLayout.LayoutParams actionsParams = OrderUi.params(-1, -2);
        actionsParams.topMargin = OrderUi.dp(activity, 12); card.addView(actions, actionsParams);
        addAction(actions, "Chỉnh sửa", true, () -> showForm(voucher));
        addAction(actions, "Phát voucher", false, () -> showIssue(voucher));
    }

    private void addAction(LinearLayout row, String text, boolean primary, Runnable action) {
        TextView button = OrderUi.text(activity, text, 12, primary ? Color.WHITE : OrderUi.COFFEE, true);
        button.setGravity(Gravity.CENTER); button.setPadding(0, OrderUi.dp(activity, 10), 0, OrderUi.dp(activity, 10));
        button.setBackground(OrderUi.shape(primary ? OrderUi.COFFEE : Color.rgb(247, 243, 238), OrderUi.dp(activity, 10)));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1);
        if (row.getChildCount() > 0) params.leftMargin = OrderUi.dp(activity, 6);
        row.addView(button, params); button.setOnClickListener(v -> action.run());
    }

    private String benefit(BackendApi.AdminVoucher voucher) {
        switch (voucher.type) {
            case "PERCENT": return "Giảm " + clean(voucher.value) + "%" + (voucher.maxDiscount > 0 ? " · tối đa " + money(voucher.maxDiscount) : "");
            case "FIXED": return "Giảm " + money(voucher.value);
            case "FREESHIP": return "Miễn phí giao hàng";
            case "FREE_ITEM": return "Tặng sản phẩm #" + (voucher.freeProductId == null ? "?" : voucher.freeProductId);
            default: return voucher.type;
        }
    }

    private boolean isExpired(BackendApi.AdminVoucher voucher) {
        Calendar end = parseCalendar(voucher.endAt);
        return end != null && end.before(Calendar.getInstance());
    }

    private boolean isRunning(BackendApi.AdminVoucher voucher) {
        Calendar start = parseCalendar(voucher.startAt);
        return voucher.available && !isExpired(voucher)
                && (start == null || !start.after(Calendar.getInstance()));
    }

    private String voucherState(BackendApi.AdminVoucher voucher) {
        if (isExpired(voucher)) return "Hết hạn";
        if (!voucher.available) return "Tạm dừng";
        Calendar start = parseCalendar(voucher.startAt);
        return start != null && start.after(Calendar.getInstance()) ? "Sắp chạy" : "Đang chạy";
    }

    private Calendar parseCalendar(String value) {
        try {
            Calendar parsed = Calendar.getInstance();
            parsed.setTime(new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.ROOT).parse(value));
            return parsed;
        } catch (Exception ignored) { return null; }
    }

    private void confirmDisable(BackendApi.AdminVoucher voucher) {
        new AlertDialog.Builder(activity).setTitle("Tắt voucher")
                .setMessage("Voucher " + voucher.code + " sẽ ngừng áp dụng. Lịch sử sử dụng vẫn được giữ.")
                .setNegativeButton("Hủy", null).setPositiveButton("Tắt voucher", (dialog, which) ->
                        api.disableAdminVoucher(voucher.id, new BackendApi.Callback<Void>() {
                            @Override public void onSuccess(Void ignored) { Toast.makeText(activity, "Đã tắt voucher.", Toast.LENGTH_SHORT).show(); refresh(); }
                            @Override public void onError(BackendApi.ApiError error) { toastError(error); }
                        })).show();
    }

    private void showIssue(BackendApi.AdminVoucher preselected) {
        LinearLayout root = OrderUi.column(activity); OrderUi.applyBackground(root);
        LinearLayout header = OrderUi.row(activity);
        header.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 16), OrderUi.dp(activity, 20), OrderUi.dp(activity, 12));
        TextView back = OrderUi.text(activity, "‹", 32, OrderUi.INK, false); back.setGravity(Gravity.CENTER);
        back.setBackground(OrderUi.shape(Color.WHITE, OrderUi.dp(activity, 14)));
        header.addView(back, OrderUi.params(OrderUi.dp(activity, 44), OrderUi.dp(activity, 44)));
        Runnable backToList = () -> {
            AdminTabBar.setNextTransition(activity, UiMotion.TransitionType.POP);
            show();
        };
        navigator.setSubScreenBack(backToList);
        UiMotion.attachPressFeedback(back, 0.92f);
        back.setOnClickListener(v -> backToList.run());
        LinearLayout heading = OrderUi.column(activity);
        heading.addView(OrderUi.text(activity, "Phát hành voucher", 20, OrderUi.INK, true));
        TextView subtitle = OrderUi.text(activity, "Mộc Miên Coffee · Admin", 12, OrderUi.MUTED, false);
        LinearLayout.LayoutParams subp = OrderUi.params(-1, -2); subp.topMargin = OrderUi.dp(activity, 3); heading.addView(subtitle, subp);
        LinearLayout.LayoutParams hp = OrderUi.params(0, -2); hp.weight = 1; hp.leftMargin = OrderUi.dp(activity, 12); header.addView(heading, hp);
        root.addView(header);
        ScrollView scroll = new ScrollView(activity); scroll.setFillViewport(false);
        LinearLayout form = OrderUi.column(activity); form.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 8), OrderUi.dp(activity, 20), OrderUi.dp(activity, 20));
        scroll.addView(form); root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout voucherCard = issueCard(form);
        Spinner voucherSpinner = spinner(new String[]{"Đang tải voucher..."});
        voucherSpinner.setBackground(issueFieldShape(Color.rgb(248, 246, 241), Color.rgb(226, 215, 202)));
        voucherSpinner.setPopupBackgroundDrawable(OrderUi.shape(Color.WHITE, OrderUi.dp(activity, 14)));
        voucherSpinner.setDropDownVerticalOffset(OrderUi.dp(activity, 5));
        addField(voucherCard, "Chọn voucher đã tạo", voucherSpinner);

        LinearLayout customerCard = issueCard(form);
        addSection(customerCard, "Đối tượng nhận voucher", "Chọn cách khách nhận voucher.");
        RadioGroup recipientModes = new RadioGroup(activity);
        recipientModes.setOrientation(RadioGroup.VERTICAL);
        RadioButton publicModeChoice = issueRadio("Công khai – Khách tự nhận");
        RadioButton specificModeChoice = issueRadio("Khách hàng cụ thể");
        recipientModes.addView(publicModeChoice, OrderUi.params(-1, -2));
        recipientModes.addView(specificModeChoice, OrderUi.params(-1, -2));
        customerCard.addView(recipientModes);
        LinearLayout publicDetails = OrderUi.column(activity);
        TextView publicCode = dateButtonText("Mã voucher: —", false);
        LinearLayout.LayoutParams publicCodeParams = OrderUi.params(-1, -2);
        publicCodeParams.topMargin = OrderUi.dp(activity, 10); publicDetails.addView(publicCode, publicCodeParams);
        customerCard.addView(publicDetails);
        LinearLayout specificDetails = OrderUi.column(activity);
        EditText searchInput = input("Tên, SĐT, email hoặc mã thành viên...", false);
        searchInput.setBackgroundColor(Color.TRANSPARENT);
        searchInput.setPadding(0, OrderUi.dp(activity, 8), OrderUi.dp(activity, 10), OrderUi.dp(activity, 8));
        LinearLayout searchBox = OrderUi.row(activity);
        searchBox.setPadding(OrderUi.dp(activity, 12), 0, OrderUi.dp(activity, 4), 0);
        searchBox.setBackground(issueFieldShape(Color.rgb(248, 246, 241), Color.rgb(226, 215, 202)));
        TextView searchIcon = OrderUi.text(activity, "⌕", 25, OrderUi.COFFEE, true);
        searchIcon.setGravity(Gravity.CENTER);
        searchBox.addView(searchIcon, OrderUi.params(OrderUi.dp(activity, 30), OrderUi.dp(activity, 48)));
        searchBox.addView(searchInput, new LinearLayout.LayoutParams(0, -2, 1));
        addField(specificDetails, "Tìm kiếm khách hàng", searchBox);
        searchInput.setOnFocusChangeListener((view, focused) -> searchBox.setBackground(issueFieldShape(
                Color.rgb(248, 246, 241), focused ? OrderUi.COFFEE : Color.rgb(226, 215, 202))));
        LinearLayout suggestions = OrderUi.column(activity); specificDetails.addView(suggestions);
        customerCard.addView(specificDetails);
        boolean[] publicMode = {activity.getSharedPreferences("voucher_issue_sessions", Activity.MODE_PRIVATE)
                .getBoolean("last_public_mode", false)};
        publicModeChoice.setChecked(publicMode[0]);
        specificModeChoice.setChecked(!publicMode[0]);
        publicDetails.setVisibility(publicMode[0] ? View.VISIBLE : View.GONE);
        specificDetails.setVisibility(publicMode[0] ? View.GONE : View.VISIBLE);
        TextView send = OrderUi.text(activity, "Phát voucher", 14, Color.WHITE, true);
        send.setGravity(Gravity.CENTER); send.setPadding(0, OrderUi.dp(activity, 14), 0, OrderUi.dp(activity, 14));
        send.setBackground(OrderUi.shape(OrderUi.COFFEE, OrderUi.dp(activity, 14)));
        LinearLayout.LayoutParams sendParams = OrderUi.params(-1, -2);
        sendParams.setMargins(OrderUi.dp(activity, 20), OrderUi.dp(activity, 8), OrderUi.dp(activity, 20), OrderUi.dp(activity, 18));
        root.addView(send, sendParams);
        List<BackendApi.AdminVoucher> campaigns = new ArrayList<>();
        List<BackendApi.VoucherMember> allMembers = new ArrayList<>();
        java.util.LinkedHashMap<String, BackendApi.VoucherMember> selectedMembers = new java.util.LinkedHashMap<>();
        boolean[] membersLoaded = {false};
        Runnable[] renderMembers = {null};
        Runnable[] renderSelectedSummary = {null};
        Runnable[] restoreSelectedMembers = {null};
        renderSelectedSummary[0] = () -> {
            updateGiftButton(send, campaigns, voucherSpinner, selectedMembers.size(), publicMode, publicCode);
        };
        restoreSelectedMembers[0] = () -> {
            long voucherId = selectedVoucherId(campaigns, voucherSpinner);
            selectedMembers.clear();
            if (voucherId <= 0) return;
            Set<String> saved = selectedMemberCodes(voucherId);
            Set<String> issued = issuedMemberCodes(voucherId);
            for (BackendApi.VoucherMember member : allMembers) {
                if (saved.contains(member.memberCode) && !issued.contains(member.memberCode)) {
                    selectedMembers.put(member.memberCode, member);
                }
            }
            renderSelectedSummary[0].run();
        };
        renderMembers[0] = () -> {
            suggestions.removeAllViews();
            String query = searchInput.getText().toString().trim().toLowerCase(Locale.ROOT);
            int matches = 0;
            for (BackendApi.VoucherMember member : allMembers) {
                String searchable = (member.name + " " + member.phone + " " + member.email + " " + member.memberCode)
                        .toLowerCase(Locale.ROOT);
                if (!query.isEmpty() && !searchable.contains(query)) continue;
                matches++;
                long currentVoucherId = selectedVoucherId(campaigns, voucherSpinner);
                boolean issued = currentVoucherId > 0 && issuedMemberCodes(currentVoucherId).contains(member.memberCode);
                boolean dismissedIssued = currentVoucherId > 0
                        && dismissedIssuedMemberCodes(currentVoucherId).contains(member.memberCode);
                boolean selected = selectedMembers.containsKey(member.memberCode);
                boolean highlighted = selected || issued && !dismissedIssued;
                LinearLayout result = OrderUi.row(activity);
                result.setPadding(OrderUi.dp(activity, 14), OrderUi.dp(activity, 11), OrderUi.dp(activity, 12), OrderUi.dp(activity, 11));
                result.setBackground(issueMemberShape(highlighted));
                LinearLayout info = OrderUi.column(activity);
                info.addView(OrderUi.text(activity, member.name, 14, OrderUi.INK, false));
                String contact = (member.phone.isEmpty() ? "" : member.phone + " · ") + member.memberCode;
                LinearLayout.LayoutParams detailLp = OrderUi.params(-1, -2); detailLp.topMargin = OrderUi.dp(activity, 2);
                info.addView(OrderUi.text(activity, contact, 12, OrderUi.MUTED, false), detailLp);
                result.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
                if (member.tier != null && !member.tier.trim().isEmpty()) {
                    TextView tierBadge = OrderUi.text(activity, member.tier, 11, OrderUi.COFFEE, true);
                    tierBadge.setPadding(OrderUi.dp(activity, 10), OrderUi.dp(activity, 6), OrderUi.dp(activity, 10), OrderUi.dp(activity, 6));
                    tierBadge.setBackground(OrderUi.shape(Color.WHITE, OrderUi.dp(activity, 18)));
                    result.addView(tierBadge, OrderUi.params(-2, -2));
                }
                LinearLayout.LayoutParams rp = OrderUi.params(-1, -2); rp.topMargin = OrderUi.dp(activity, 6); suggestions.addView(result, rp);
                result.setOnClickListener(v -> {
                    long voucherId = selectedVoucherId(campaigns, voucherSpinner);
                    if (issued) {
                        Set<String> dismissed = dismissedIssuedMemberCodes(voucherId);
                        if (dismissed.contains(member.memberCode)) dismissed.remove(member.memberCode);
                        else dismissed.add(member.memberCode);
                        saveDismissedIssuedMembers(voucherId, dismissed);
                        renderMembers[0].run();
                        return;
                    }
                    if (voucherId > 0) {
                        Set<String> saved = selectedMemberCodes(voucherId);
                        if (saved.contains(member.memberCode)) saved.remove(member.memberCode);
                        else saved.add(member.memberCode);
                        saveSelectedMembers(voucherId, saved);
                        selectedMembers.clear();
                        Set<String> issuedCodes = issuedMemberCodes(voucherId);
                        for (BackendApi.VoucherMember candidate : allMembers) {
                            if (saved.contains(candidate.memberCode) && !issuedCodes.contains(candidate.memberCode)) {
                                selectedMembers.put(candidate.memberCode, candidate);
                            }
                        }
                    }
                    renderMembers[0].run(); renderSelectedSummary[0].run();
                });
            }
            if (allMembers.isEmpty()) {
                TextView empty = OrderUi.text(activity, membersLoaded[0] ? "Chưa có khách hàng" : "Đang tải danh sách khách hàng…", 12, OrderUi.MUTED, false);
                suggestions.addView(empty, OrderUi.params(-1, -2));
            } else if (matches == 0) {
                TextView empty = OrderUi.text(activity, "Không tìm thấy khách hàng", 12, OrderUi.MUTED, false);
                suggestions.addView(empty, OrderUi.params(-1, -2));
            }
        };
        publicModeChoice.setOnCheckedChangeListener((button, checked) -> {
            button.setBackground(checked ? OrderUi.shape(OrderUi.BG, OrderUi.dp(activity, 14)) : null);
            if (!checked) return;
            UiMotion.beginDelayedTransition(form, 200);
            publicMode[0] = true; publicDetails.setVisibility(View.VISIBLE); specificDetails.setVisibility(View.GONE);
            activity.getSharedPreferences("voucher_issue_sessions", Activity.MODE_PRIVATE)
                    .edit().putBoolean("last_public_mode", true).apply();
            updateGiftButton(send, campaigns, voucherSpinner, selectedMembers.size(), publicMode, publicCode);
        });
        specificModeChoice.setOnCheckedChangeListener((button, checked) -> {
            button.setBackground(checked ? OrderUi.shape(OrderUi.BG, OrderUi.dp(activity, 14)) : null);
            if (!checked) return;
            UiMotion.beginDelayedTransition(form, 200);
            publicMode[0] = false; publicDetails.setVisibility(View.GONE); specificDetails.setVisibility(View.VISIBLE);
            activity.getSharedPreferences("voucher_issue_sessions", Activity.MODE_PRIVATE)
                    .edit().putBoolean("last_public_mode", false).apply();
            updateGiftButton(send, campaigns, voucherSpinner, selectedMembers.size(), publicMode, publicCode);
        });
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { renderMembers[0].run(); }
            @Override public void afterTextChanged(Editable s) { }
        });
        renderSelectedSummary[0].run();
        renderMembers[0].run();
        loadVoucherMemberPages(0, new ArrayList<>(), new BackendApi.Callback<List<BackendApi.VoucherMember>>() {
            @Override public void onSuccess(List<BackendApi.VoucherMember> members) {
                allMembers.clear(); allMembers.addAll(members); membersLoaded[0] = true;
                restoreSelectedMembers[0].run(); renderMembers[0].run();
            }
            @Override public void onError(BackendApi.ApiError error) {
                membersLoaded[0] = true;
                suggestions.removeAllViews(); toastError(error);
            }
        });
        api.getAdminVouchers(null, true, new BackendApi.Callback<List<BackendApi.AdminVoucher>>() {
            @Override public void onSuccess(List<BackendApi.AdminVoucher> vouchers) {
                List<BackendApi.AdminVoucher> running = new ArrayList<>();
                for (BackendApi.AdminVoucher voucher : vouchers) if (isRunning(voucher)) running.add(voucher);
                campaigns.clear();
                int limitedCount = 0;
                for (BackendApi.AdminVoucher voucher : running) {
                    if (voucher.usageLimit == null) campaigns.add(voucher);
                    else limitedCount++;
                }
                final int totalLimited = limitedCount;
                int[] checked = {0};
                Runnable finishLoading = () -> {
                    if (checked[0] != totalLimited) return;
                    List<String> labels = new ArrayList<>();
                    for (BackendApi.AdminVoucher voucher : campaigns) labels.add(voucher.code + " – " + voucher.title);
                    if (labels.isEmpty()) labels.add("Không có voucher còn lượt phát");
                    voucherSpinner.setAdapter(issueVoucherAdapter(labels, voucherSpinner));
                    if (preselected != null) for (int i = 0; i < campaigns.size(); i++) {
                        if (campaigns.get(i).id == preselected.id) voucherSpinner.setSelection(i);
                    }
                    restoreSelectedMembers[0].run();
                    updateGiftButton(send, campaigns, voucherSpinner, selectedMembers.size(), publicMode, publicCode);
                    renderMembers[0].run();
                };
                if (limitedCount == 0) { finishLoading.run(); return; }
                for (BackendApi.AdminVoucher voucher : running) {
                    if (voucher.usageLimit == null) continue;
                    api.getVoucherUsage(voucher.id, new BackendApi.Callback<List<BackendApi.VoucherUsage>>() {
                        @Override public void onSuccess(List<BackendApi.VoucherUsage> rows) {
                            int used = 0;
                            for (BackendApi.VoucherUsage row : rows) if ("USED".equalsIgnoreCase(row.status)) used++;
                            if (used < voucher.usageLimit) campaigns.add(voucher);
                            checked[0]++; finishLoading.run();
                        }
                        @Override public void onError(BackendApi.ApiError error) {
                            checked[0]++; finishLoading.run();
                        }
                    });
                }
            }
            @Override public void onError(BackendApi.ApiError error) { toastError(error); }
        });
        voucherSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                restoreSelectedMembers[0].run(); renderMembers[0].run();
                updateGiftButton(send, campaigns, voucherSpinner, selectedMembers.size(), publicMode, publicCode);
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) { updateGiftButton(send, campaigns, voucherSpinner, selectedMembers.size(), publicMode, publicCode); }
        });
        send.setOnClickListener(v -> {
            int index = voucherSpinner.getSelectedItemPosition();
            if (index < 0 || index >= campaigns.size()) return;
            BackendApi.AdminVoucher voucher = campaigns.get(index);
            if (publicMode[0]) {
                activity.getSharedPreferences("voucher_issue_sessions", Activity.MODE_PRIVATE)
                        .edit().putBoolean("public_" + voucher.id, true).apply();
                toast("Đã lưu voucher công khai.");
                show();
                return;
            }
            if (selectedMembers.isEmpty()) return;
            List<BackendApi.VoucherMember> recipients = new ArrayList<>(selectedMembers.values());
            AlertDialog confirmation = new AlertDialog.Builder(activity, R.style.CoffeeAdminPickerDialog)
                    .setTitle("Xác nhận phát voucher")
                    .setMessage("Phát mã " + voucher.code + " cho " + recipients.size() + " khách hàng đã chọn?")
                    .setNegativeButton("Kiểm tra lại", null).setPositiveButton("Xác nhận", (dialog, which) -> {
                        giftSelectedMembers(voucher, recipients, 0, 0, 0, send);
                    }).create();
            confirmation.setOnShowListener(ignored -> {
                AdminDialogs.applyRoundedWindow(activity, confirmation);
                confirmation.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(OrderUi.MUTED);
                confirmation.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(OrderUi.COFFEE);
            });
            confirmation.show();
        });
        UiMotion.attachPressFeedback(send, 0.96f);
        AdminTabBar.setContent(activity, root, UiMotion.TransitionType.PUSH);
        AdminTabBar.install(activity, navigator, AdminTabBar.MORE);
    }

    private void updateGiftButton(TextView button, List<BackendApi.AdminVoucher> vouchers,
                                  Spinner spinner, int selectedCount,
                                  boolean[] publicMode, TextView publicCode) {
        int selectedIndex = spinner.getSelectedItemPosition();
        boolean voucherSelected = selectedIndex >= 0 && selectedIndex < vouchers.size();
        boolean enabled = voucherSelected && (publicMode[0] || selectedCount > 0);
        button.setText("Lưu và phát voucher");
        publicCode.setText(voucherSelected ? "Mã voucher: " + vouchers.get(selectedIndex).code : "Mã voucher: —");
        button.setEnabled(enabled); button.setAlpha(enabled ? 1f : .45f);
    }

    private void loadVoucherMemberPages(int page, List<BackendApi.VoucherMember> collected,
                                        BackendApi.Callback<List<BackendApi.VoucherMember>> callback) {
        api.getVoucherMembersPage(null, page, new BackendApi.Callback<BackendApi.VoucherMemberPage>() {
            @Override public void onSuccess(BackendApi.VoucherMemberPage result) {
                collected.addAll(result.members);
                if (page + 1 < result.totalPages) loadVoucherMemberPages(page + 1, collected, callback);
                else callback.onSuccess(collected);
            }
            @Override public void onError(BackendApi.ApiError error) { callback.onError(error); }
        });
    }

    private void giftSelectedMembers(BackendApi.AdminVoucher voucher, List<BackendApi.VoucherMember> recipients,
                                     int index, int sent, int failed, TextView button) {
        if (index >= recipients.size()) {
            if (failed == 0) { toast("Đã phát voucher " + voucher.code + " cho " + sent + " khách hàng."); show(); }
            else {
                toast("Đã phát cho " + sent + "/" + recipients.size() + " khách; " + failed + " khách chưa thành công.");
                show();
            }
            return;
        }
        BackendApi.VoucherMember member = recipients.get(index);
        button.setEnabled(false); button.setText("Đang phát " + (index + 1) + "/" + recipients.size() + "...");
        api.giftVoucher(member.memberCode, voucher.id, new BackendApi.Callback<String>() {
            @Override public void onSuccess(String result) {
                rememberIssuedMember(voucher.id, member.memberCode);
                Set<String> selected = selectedMemberCodes(voucher.id);
                selected.remove(member.memberCode);
                saveSelectedMembers(voucher.id, selected);
                giftSelectedMembers(voucher, recipients, index + 1, sent + 1, failed, button);
            }
            @Override public void onError(BackendApi.ApiError error) {
                giftSelectedMembers(voucher, recipients, index + 1, sent, failed + 1, button);
            }
        });
    }

    private long selectedVoucherId(List<BackendApi.AdminVoucher> vouchers, Spinner spinner) {
        int index = spinner.getSelectedItemPosition();
        return index >= 0 && index < vouchers.size() ? vouchers.get(index).id : -1;
    }

    private Set<String> issuedMemberCodes(long voucherId) {
        Set<String> stored = activity.getSharedPreferences("voucher_issue_sessions", Activity.MODE_PRIVATE)
                .getStringSet("members_" + voucherId, null);
        return stored == null ? new HashSet<>() : new HashSet<>(stored);
    }

    private Set<String> selectedMemberCodes(long voucherId) {
        Set<String> stored = activity.getSharedPreferences("voucher_issue_sessions", Activity.MODE_PRIVATE)
                .getStringSet("selected_" + voucherId, null);
        return stored == null ? new HashSet<>() : new HashSet<>(stored);
    }

    private Set<String> dismissedIssuedMemberCodes(long voucherId) {
        Set<String> stored = activity.getSharedPreferences("voucher_issue_sessions", Activity.MODE_PRIVATE)
                .getStringSet("dismissed_" + voucherId, null);
        return stored == null ? new HashSet<>() : new HashSet<>(stored);
    }

    private void saveSelectedMembers(long voucherId, Set<String> codes) {
        activity.getSharedPreferences("voucher_issue_sessions", Activity.MODE_PRIVATE)
                .edit().putStringSet("selected_" + voucherId, new HashSet<>(codes)).apply();
    }

    private void saveDismissedIssuedMembers(long voucherId, Set<String> codes) {
        activity.getSharedPreferences("voucher_issue_sessions", Activity.MODE_PRIVATE)
                .edit().putStringSet("dismissed_" + voucherId, new HashSet<>(codes)).apply();
    }

    private void rememberIssuedMember(long voucherId, String memberCode) {
        Set<String> codes = issuedMemberCodes(voucherId);
        codes.add(memberCode);
        activity.getSharedPreferences("voucher_issue_sessions", Activity.MODE_PRIVATE)
                .edit().putStringSet("members_" + voucherId, codes).apply();
    }

    private GradientDrawable issueMemberShape(boolean selected) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(selected ? Color.rgb(241, 233, 223) : OrderUi.BG);
        shape.setCornerRadius(OrderUi.dp(activity, 16));
        shape.setStroke(OrderUi.dp(activity, selected ? 2 : 1),
                selected ? OrderUi.COFFEE : Color.rgb(236, 226, 216));
        return shape;
    }

    private RadioButton issueRadio(String label) {
        RadioButton radio = new RadioButton(activity);
        radio.setText(label); radio.setTextSize(14); radio.setTextColor(OrderUi.INK);
        radio.setButtonTintList(new android.content.res.ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{OrderUi.COFFEE, OrderUi.MUTED}));
        radio.setPadding(OrderUi.dp(activity, 4), OrderUi.dp(activity, 5), OrderUi.dp(activity, 4), OrderUi.dp(activity, 5));
        return radio;
    }

    private ArrayAdapter<String> issueVoucherAdapter(List<String> labels, Spinner spinner) {
        return new ArrayAdapter<String>(activity, 0, labels) {
            @Override public View getView(int position, View recycled, android.view.ViewGroup parent) {
                TextView row = recycled instanceof TextView ? (TextView) recycled : new TextView(activity);
                row.setText(getItem(position) + "     ▾"); row.setTextSize(14); row.setTextColor(OrderUi.INK);
                row.setGravity(Gravity.CENTER_VERTICAL); row.setMinHeight(OrderUi.dp(activity, 48));
                row.setPadding(OrderUi.dp(activity, 12), 0, OrderUi.dp(activity, 8), 0);
                row.setBackgroundColor(Color.TRANSPARENT);
                return row;
            }
            @Override public View getDropDownView(int position, View recycled, android.view.ViewGroup parent) {
                TextView row = recycled instanceof TextView ? (TextView) recycled : new TextView(activity);
                boolean selected = position == spinner.getSelectedItemPosition();
                row.setText(getItem(position)); row.setTextSize(14);
                row.setTextColor(selected ? Color.WHITE : OrderUi.INK);
                row.setGravity(Gravity.CENTER_VERTICAL); row.setMinHeight(OrderUi.dp(activity, 48));
                row.setPadding(OrderUi.dp(activity, 14), 0, OrderUi.dp(activity, 14), 0);
                row.setBackground(selected ? OrderUi.shape(OrderUi.COFFEE, OrderUi.dp(activity, 10))
                        : OrderUi.shape(Color.WHITE, OrderUi.dp(activity, 10)));
                return row;
            }
        };
    }

    private GradientDrawable issueFieldShape(int fillColor, int strokeColor) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fillColor);
        shape.setCornerRadius(OrderUi.dp(activity, 14));
        shape.setStroke(OrderUi.dp(activity, 1), strokeColor);
        return shape;
    }
    private void showUsage(BackendApi.AdminVoucher voucher) {
        AlertDialog loading = new AlertDialog.Builder(activity).setTitle("Lịch sử · " + voucher.code)
                .setMessage("Đang tải lịch sử sử dụng...").setNegativeButton("Đóng", null).create();
        loading.show();
        api.getVoucherUsage(voucher.id, new BackendApi.Callback<List<BackendApi.VoucherUsage>>() {
            @Override public void onSuccess(List<BackendApi.VoucherUsage> rows) {
                loading.dismiss();
                StringBuilder text = new StringBuilder();
                if (rows.isEmpty()) text.append("Voucher chưa có lượt sử dụng.");
                for (BackendApi.VoucherUsage row : rows) {
                    if (text.length() > 0) text.append("\n\n");
                    text.append(row.memberCode).append(" · ").append(row.orderCode)
                            .append("\nGiảm ").append(money(row.discountAmount)).append(" · ").append(row.status)
                            .append("\n").append(displayDate(row.usedAt));
                }
                new AlertDialog.Builder(activity).setTitle("Lịch sử · " + voucher.code)
                        .setMessage(text.toString()).setPositiveButton("Đóng", null).show();
            }
            @Override public void onError(BackendApi.ApiError error) { loading.dismiss(); toastError(error); }
        });
    }

    private void showForm(BackendApi.AdminVoucher voucher) {
        boolean editing = voucher != null;
        boolean[] dirty = {false}; boolean[] formReady = {false};
        LinearLayout root = OrderUi.column(activity); OrderUi.applyBackground(root);
        LinearLayout header = OrderUi.row(activity);
        header.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 18), OrderUi.dp(activity, 20), OrderUi.dp(activity, 16));
        TextView back = OrderUi.text(activity, "‹", 32, OrderUi.INK, false); back.setGravity(Gravity.CENTER);
        back.setBackground(OrderUi.shape(Color.WHITE, OrderUi.dp(activity, 14)));
        header.addView(back, OrderUi.params(OrderUi.dp(activity, 44), OrderUi.dp(activity, 44)));
        navigator.setSubScreenBack(() -> confirmLeave(dirty[0]));
        UiMotion.attachPressFeedback(back, 0.92f);
        back.setOnClickListener(v -> confirmLeave(dirty[0]));
        LinearLayout titleColumn = OrderUi.column(activity);
        titleColumn.addView(OrderUi.text(activity, editing ? "Chỉnh sửa Voucher" : "Tạo Voucher mới", 21, OrderUi.INK, true));
        TextView subtitle = OrderUi.text(activity, "Thiết lập thông tin ưu đãi", 13, OrderUi.MUTED, false);
        LinearLayout.LayoutParams subtitleParams = OrderUi.params(-1, -2); subtitleParams.topMargin = OrderUi.dp(activity, 2); titleColumn.addView(subtitle, subtitleParams);
        LinearLayout.LayoutParams titleParams = OrderUi.params(0, -2); titleParams.weight = 1; titleParams.leftMargin = OrderUi.dp(activity, 12); header.addView(titleColumn, titleParams);
        root.addView(header);
        View divider = new View(activity); divider.setBackgroundColor(Color.rgb(235, 228, 219));
        root.addView(divider, new LinearLayout.LayoutParams(-1, OrderUi.dp(activity, 1)));

        ScrollView scroll = new ScrollView(activity); scroll.setFillViewport(false);
        LinearLayout form = OrderUi.column(activity);
        form.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 18), OrderUi.dp(activity, 20), OrderUi.dp(activity, 18));
        scroll.addView(form); root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        EditText title = input("Ví dụ: Giáng sinh cùng Mộc Miên", false);
        title.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(50)});
        addField(form, "Tên chương trình", title);
        EditText code = input("VD: NOEL10", false);
        code.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        code.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(40)});
        int[] selectedType = {0};
        TextView type = dateButtonText(VOUCHER_TYPE_LABELS[0], false);
        LinearLayout codeCol = OrderUi.column(activity), typeCol = OrderUi.column(activity), idTypeRow = OrderUi.row(activity);
        addField(codeCol, "Mã voucher", code); addField(typeCol, "Loại giảm giá", type); addPair(form, idTypeRow, codeCol, typeCol);

        EditText value = input("10%", false); value.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText maxDiscount = input("30.000đ", false); maxDiscount.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText freeProductId = input("ID sản phẩm", false); freeProductId.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        LinearLayout valueCol = OrderUi.column(activity), maxCol = OrderUi.column(activity), productCol = OrderUi.column(activity);
        addField(valueCol, "Mức giảm (%)", value); addField(maxCol, "Giảm tối đa (đ)", maxDiscount);
        addField(productCol, "Sản phẩm tặng · ID", freeProductId);
        LinearLayout promoRow = OrderUi.row(activity);
        promoRow.addView(valueCol, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams maxParams = new LinearLayout.LayoutParams(0, -2, 1); maxParams.leftMargin = OrderUi.dp(activity, 10);
        promoRow.addView(maxCol, maxParams); form.addView(promoRow);
        LinearLayout.LayoutParams productParams = OrderUi.params(-1, -2); productParams.topMargin = OrderUi.dp(activity, 2);
        form.addView(productCol, productParams);

        EditText minOrder = input("100.000đ", false); minOrder.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText usageLimit = input("100", false); usageLimit.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        LinearLayout limitsRow = OrderUi.row(activity); LinearLayout minCol = OrderUi.column(activity), countCol = OrderUi.column(activity);
        addField(minCol, "Đơn tối thiểu (đ)", minOrder); addField(countCol, "Số lượng phát", usageLimit); addPair(form, limitsRow, minCol, countCol);

        TextView timeSection = OrderUi.text(activity, "Thời gian áp dụng", 14, OrderUi.INK, true);
        LinearLayout.LayoutParams timeParams = OrderUi.params(-1, -2); timeParams.topMargin = OrderUi.dp(activity, 18); form.addView(timeSection, timeParams);
        Calendar start = Calendar.getInstance(); start.set(Calendar.HOUR_OF_DAY, 0); start.set(Calendar.MINUTE, 0); start.set(Calendar.SECOND, 0);
        Calendar end = (Calendar) start.clone(); end.add(Calendar.DAY_OF_MONTH, 7); end.set(Calendar.HOUR_OF_DAY, 23); end.set(Calendar.MINUTE, 59);
        if (editing) { setCalendar(start, voucher.startAt); setCalendar(end, voucher.endAt); }
        TextView startDate = dateButton(start), endDate = dateButton(end);
        LinearLayout datesRow = OrderUi.row(activity); LinearLayout startCol = OrderUi.column(activity), endCol = OrderUi.column(activity);
        addField(startCol, "Ngày bắt đầu", startDate); addField(endCol, "Ngày kết thúc", endDate); addPair(form, datesRow, startCol, endCol);
        startDate.setOnClickListener(v -> { pickDate(start, startDate, null, false); dirty[0] = true; });
        endDate.setOnClickListener(v -> { pickDate(end, endDate, start, true); dirty[0] = true; });

        EditText desc = input("Mô tả cho khách hàng", true); addField(form, "Mô tả", desc);
        EditText perUser = input("Không giới hạn", false); perUser.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        EditText beanCost = input("0", false); beanCost.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        LinearLayout extraRow = OrderUi.row(activity); LinearLayout perCol = OrderUi.column(activity), beanCol = OrderUi.column(activity);
        addField(perCol, "Lượt tối đa mỗi khách", perUser); addField(beanCol, "Bean cần đổi", beanCost); addPair(form, extraRow, perCol, beanCol);
        List<String> selectedTiers = new ArrayList<>();
        if (editing && voucher.tierRequired != null && !voucher.tierRequired.trim().isEmpty()) {
            selectedTiers.add(voucher.tierRequired.trim().toUpperCase(Locale.ROOT));
        }
        List<BackendApi.VoucherTier> tierOptions = new ArrayList<>();
        boolean[] tierOptionsLoaded = {false};
        LinearLayout tierChoices = OrderUi.column(activity);
        addField(form, "Hạng thành viên yêu cầu", tierChoices);
        api.getVoucherTiers(new BackendApi.Callback<List<BackendApi.VoucherTier>>() {
            @Override public void onSuccess(List<BackendApi.VoucherTier> result) {
                tierOptions.clear();
                List<String> validCodes = new ArrayList<>();
                for (BackendApi.VoucherTier option : result) {
                    String normalizedCode = option.code.trim().toUpperCase(Locale.ROOT);
                    validCodes.add(normalizedCode);
                    if (option.available || selectedTiers.contains(normalizedCode)) tierOptions.add(option);
                }
                selectedTiers.removeIf(code -> !validCodes.contains(code.trim().toUpperCase(Locale.ROOT)));
                tierOptionsLoaded[0] = true;
                renderTierChoices(tierChoices, tierOptions, selectedTiers, dirty);
            }
            @Override public void onError(BackendApi.ApiError error) { toastError(error); }
        });
        CheckBox firstOrder = new CheckBox(activity); firstOrder.setText("Chỉ áp dụng cho đơn hàng đầu tiên"); firstOrder.setTextColor(OrderUi.INK);
        firstOrder.setButtonTintList(android.content.res.ColorStateList.valueOf(OrderUi.COFFEE));
        LinearLayout.LayoutParams firstParams = OrderUi.params(-1, -2); firstParams.topMargin = OrderUi.dp(activity, 8); form.addView(firstOrder, firstParams);

        if (editing) {
            code.setText(voucher.code); code.setEnabled(false); code.setAlpha(.65f);
            title.setText(voucher.title); desc.setText(voucher.description);
            value.setText(clean(voucher.value)); maxDiscount.setText(voucher.maxDiscount > 0 ? clean(voucher.maxDiscount) : "");
            minOrder.setText(clean(voucher.minOrder)); firstOrder.setChecked(voucher.firstOrderOnly);
            beanCost.setText(String.valueOf(voucher.beanCost));
            freeProductId.setText(voucher.freeProductId == null ? "" : String.valueOf(voucher.freeProductId));
            usageLimit.setText(voucher.usageLimit == null ? "" : String.valueOf(voucher.usageLimit));
            perUser.setText(voucher.usageLimitPerUser == null ? "" : String.valueOf(voucher.usageLimitPerUser));
            for (int i = 0; i < VOUCHER_TYPE_CODES.length; i++) if (VOUCHER_TYPE_CODES[i].equals(voucher.type)) selectedType[0] = i;
        }
        setVoucherTypeLabel(type, selectedType[0]);
        applyVoucherType(selectedType[0], valueCol, maxCol, productCol);
        type.setOnClickListener(v -> chooseVoucherType(type, selectedType, valueCol, maxCol, productCol, dirty));
        formReady[0] = false;
        for (EditText field : new EditText[]{code, title, desc, value, maxDiscount, minOrder, freeProductId,
                beanCost, usageLimit, perUser}) watchDirty(field, dirty);
        firstOrder.setOnCheckedChangeListener((button, checked) -> dirty[0] = true);
        code.addTextChangedListener(new TextWatcher() {
            private boolean rewriting;
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable editable) {
                if (rewriting || editing) return;
                String normalized = editable.toString().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9_-]", "");
                if (!normalized.contentEquals(editable)) { rewriting = true; code.setText(normalized); code.setSelection(normalized.length()); rewriting = false; }
            }
        });
        form.post(() -> formReady[0] = true);

        TextView save = OrderUi.text(activity, editing ? "Lưu thay đổi" : "Lưu & Tạo voucher", 15, Color.WHITE, true);
        save.setGravity(Gravity.CENTER); save.setBackground(OrderUi.shape(OrderUi.COFFEE, OrderUi.dp(activity, 16)));
        save.setPadding(0, OrderUi.dp(activity, 16), 0, OrderUi.dp(activity, 16));
        LinearLayout.LayoutParams saveParams = OrderUi.params(-1, -2);
        saveParams.setMargins(OrderUi.dp(activity, 20), OrderUi.dp(activity, 8), OrderUi.dp(activity, 20), OrderUi.dp(activity, 18));
        root.addView(save, saveParams);
        save.setOnClickListener(v -> {
            if (!tierOptionsLoaded[0]) { toast("Đang tải danh sách hạng thành viên, vui lòng thử lại."); return; }
            saveVoucher(voucher, code, title, desc, selectedType[0], value, maxDiscount,
                    minOrder, freeProductId, firstOrder, beanCost, selectedTiers, start, end, usageLimit, perUser, save);
        });
        UiMotion.attachPressFeedback(save, 0.96f);
        AdminTabBar.setContent(activity, root, UiMotion.TransitionType.PUSH);
        AdminTabBar.install(activity, navigator, AdminTabBar.MORE);
    }
    private void addPair(LinearLayout parent, LinearLayout row, View left, View right) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(0, -2, 1); rp.leftMargin = OrderUi.dp(activity, 10);
        row.addView(left, lp); row.addView(right, rp); parent.addView(row);
    }

    private void updatePairWeights(LinearLayout left, LinearLayout right, boolean percentage, boolean fixed, boolean freeship) {
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) left.getLayoutParams();
        LinearLayout.LayoutParams rp = (LinearLayout.LayoutParams) right.getLayoutParams();
        if (percentage) {
            lp.width = 0; lp.weight = 1; rp.width = 0; rp.weight = 1; rp.leftMargin = OrderUi.dp(activity, 10);
        } else if (fixed) {
            lp.width = -1; lp.weight = 0; rp.width = 0; rp.weight = 0; rp.leftMargin = 0;
        } else if (freeship) {
            lp.width = 0; lp.weight = 0; rp.width = -1; rp.weight = 0; rp.leftMargin = 0;
        } else {
            lp.width = 0; lp.weight = 0; rp.width = 0; rp.weight = 0; rp.leftMargin = 0;
        }
        left.setLayoutParams(lp); right.setLayoutParams(rp);
    }

    private void pickDate(Calendar calendar, TextView button, Calendar minDate, boolean endDate) {
        DatePickerDialog picker = new DatePickerDialog(activity, R.style.CoffeeAdminPickerDialog, (dialog, year, month, day) -> {
            calendar.set(year, month, day);
            if (endDate) { calendar.set(Calendar.HOUR_OF_DAY, 23); calendar.set(Calendar.MINUTE, 59); }
            else { calendar.set(Calendar.HOUR_OF_DAY, 0); calendar.set(Calendar.MINUTE, 0); }
            calendar.set(Calendar.SECOND, 0); button.setText(displayDay(calendar));
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
        if (minDate != null) picker.getDatePicker().setMinDate(minDate.getTimeInMillis());
        picker.setOnShowListener(ignored -> {
            if (picker.getWindow() != null) picker.getWindow().setBackgroundDrawable(OrderUi.shape(Color.WHITE, OrderUi.dp(activity, 22)));
            picker.getButton(DatePickerDialog.BUTTON_POSITIVE).setTextColor(OrderUi.COFFEE);
            picker.getButton(DatePickerDialog.BUTTON_NEGATIVE).setTextColor(OrderUi.MUTED);
        });
        picker.show();
    }
    private void renderTierChoices(LinearLayout container, List<BackendApi.VoucherTier> options,
                                   List<String> selected, boolean[] dirty) {
        container.removeAllViews();
        if (options.isEmpty()) {
            TextView empty = OrderUi.text(activity, "Chưa có hạng thành viên khả dụng", 13, OrderUi.MUTED, false);
            container.addView(empty); return;
        }
        for (BackendApi.VoucherTier option : options) {
            CheckBox choice = new CheckBox(activity);
            choice.setText(option.name); choice.setTextColor(OrderUi.INK);
            choice.setButtonTintList(new android.content.res.ColorStateList(
                    new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                    new int[]{OrderUi.COFFEE, OrderUi.MUTED}));
            choice.setPadding(OrderUi.dp(activity, 2), 0, 0, 0);
            choice.setChecked(selected.contains(option.code));
            choice.setOnCheckedChangeListener((button, checked) -> {
                if (checked && !selected.contains(option.code)) selected.add(option.code);
                if (!checked) selected.remove(option.code);
                dirty[0] = true;
            });
            container.addView(choice, OrderUi.params(-1, -2));
        }
    }

    private void chooseVoucherType(TextView field, int[] selected, LinearLayout valueCol,
                                   LinearLayout maxCol, LinearLayout productCol, boolean[] dirty) {
        LinearLayout options = OrderUi.column(activity);
        options.setBackground(OrderUi.shape(Color.WHITE, OrderUi.dp(activity, 12)));
        for (int i = 0; i < VOUCHER_TYPE_LABELS.length; i++) {
            final int position = i;
            TextView option = OrderUi.text(activity, VOUCHER_TYPE_LABELS[i], 14,
                    i == selected[0] ? Color.WHITE : OrderUi.INK, false);
            option.setGravity(Gravity.CENTER_VERTICAL);
            option.setPadding(OrderUi.dp(activity, 14), 0, OrderUi.dp(activity, 14), 0);
            option.setMinHeight(OrderUi.dp(activity, 46));
            if (i == selected[0]) option.setBackground(OrderUi.shape(OrderUi.COFFEE, OrderUi.dp(activity, 10)));
            option.setOnClickListener(v -> {
                selected[0] = position;
                setVoucherTypeLabel(field, position);
                applyVoucherType(position, valueCol, maxCol, productCol);
                dirty[0] = true;
                Object tag = field.getTag();
                if (tag instanceof PopupWindow) ((PopupWindow) tag).dismiss();
            });
            options.addView(option, OrderUi.params(-1, -2));
        }
        PopupWindow popup = new PopupWindow(options, field.getWidth(), -2, true);
        popup.setBackgroundDrawable(OrderUi.shape(Color.WHITE, OrderUi.dp(activity, 12)));
        popup.setElevation(OrderUi.dp(activity, 8));
        popup.setOutsideTouchable(true);
        popup.setTouchable(true);
        field.setTag(popup);
        popup.setOnDismissListener(() -> field.setTag(null));
        popup.showAsDropDown(field, 0, OrderUi.dp(activity, 4));
    }

    private void setVoucherTypeLabel(TextView field, int position) {
        field.setText(VOUCHER_TYPE_LABELS[position] + "     ▾");
    }

    private void applyVoucherType(int position, LinearLayout valueCol, LinearLayout maxCol, LinearLayout productCol) {
        String selected = VOUCHER_TYPE_CODES[position];
        boolean percentage = "PERCENT".equals(selected), fixed = "FIXED".equals(selected);
        boolean freeship = "FREESHIP".equals(selected), freeItem = "FREE_ITEM".equals(selected);
        valueCol.setVisibility(percentage || fixed ? View.VISIBLE : View.GONE);
        maxCol.setVisibility(percentage || freeship ? View.VISIBLE : View.GONE);
        productCol.setVisibility(freeItem ? View.VISIBLE : View.GONE);
        ((TextView) valueCol.getChildAt(0)).setText(percentage ? "Mức giảm (%)" : "Số tiền giảm (đ)");
        ((TextView) maxCol.getChildAt(0)).setText(freeship ? "Mức miễn tối đa (đ)" : "Giảm tối đa (đ)");
        updatePairWeights(valueCol, maxCol, percentage, fixed, freeship);
    }
    private void saveVoucher(BackendApi.AdminVoucher existing, EditText code, EditText title, EditText desc,
                             int type, EditText value, EditText maxDiscount, EditText minOrder,
                             EditText freeProductId, CheckBox firstOrder, EditText beanCost, List<String> tiers,
                             Calendar start, Calendar end, EditText usageLimit, EditText perUser,
                             TextView save) {
        String selected = VOUCHER_TYPE_CODES[type];
        if (tiers.size() > 1) { toast("API hiện chỉ hỗ trợ một hạng thành viên cho mỗi voucher. Hãy bỏ tích để chọn một hạng."); return; }
        if (title.getText().toString().trim().isEmpty()) { title.setError("Hãy nhập tên chương trình."); return; }
        if (code.getText().toString().trim().isEmpty()) { code.setError("Hãy nhập mã voucher."); return; }
        if (start.after(end)) { toast("Thời điểm kết thúc phải sau thời điểm bắt đầu."); return; }
        if (("PERCENT".equals(selected) || "FIXED".equals(selected)) && positive(value) <= 0) {
            value.setError("Nhập giá trị ưu đãi lớn hơn 0."); return;
        }
        if ("PERCENT".equals(selected) && positive(value) > 100) { value.setError("Phần trăm giảm không được vượt quá 100%."); return; }
        if (("PERCENT".equals(selected) || "FREESHIP".equals(selected)) && positive(maxDiscount) <= 0) {
            maxDiscount.setError("Nhập mức giảm tối đa lớn hơn 0."); return;
        }
        if ("FREE_ITEM".equals(selected) && blank(freeProductId)) { freeProductId.setError("Nhập ID sản phẩm tặng."); return; }
        JSONObject body = new JSONObject();
        try {
            body.put("code", code.getText().toString().trim().toUpperCase(Locale.ROOT));
            body.put("title", title.getText().toString().trim()); body.put("description", desc.getText().toString().trim());
            body.put("imageUrl", JSONObject.NULL); body.put("type", selected);
            body.put("value", "FREESHIP".equals(selected) ? positive(maxDiscount)
                    : "FREE_ITEM".equals(selected) ? 0 : positive(value));
            body.put("maxDiscount", ("PERCENT".equals(selected) || "FREESHIP".equals(selected))
                    ? positive(maxDiscount) : JSONObject.NULL);
            body.put("minOrder", positive(minOrder)); body.put("startAt", serverDate(start)); body.put("endAt", serverDate(end));
            body.put("usageLimit", blank(usageLimit) ? JSONObject.NULL : Long.parseLong(usageLimit.getText().toString().trim()));
            body.put("usageLimitPerUser", blank(perUser) ? JSONObject.NULL : Long.parseLong(perUser.getText().toString().trim()));
            body.put("beanCost", blank(beanCost) ? 0 : Long.parseLong(beanCost.getText().toString().trim()));
            body.put("tierRequired", tiers.isEmpty() ? JSONObject.NULL : tiers.get(0).trim().toUpperCase(Locale.ROOT));
            body.put("firstOrderOnly", firstOrder.isChecked());
            body.put("freeProductId", "FREE_ITEM".equals(selected) && !blank(freeProductId)
                    ? Long.parseLong(freeProductId.getText().toString().trim()) : JSONObject.NULL);
            body.put("available", true);
        } catch (Exception error) { toast("Kiểm tra lại các giá trị số."); return; }
        save.setEnabled(false); save.setText("Đang lưu...");
        api.saveAdminVoucher(existing == null ? null : existing.id, body, new BackendApi.Callback<BackendApi.AdminVoucher>() {
            @Override public void onSuccess(BackendApi.AdminVoucher result) { toast(existing == null ? "Đã tạo voucher." : "Đã cập nhật voucher."); show(); }
            @Override public void onError(BackendApi.ApiError error) { save.setEnabled(true); save.setText(existing == null ? "Tạo voucher" : "Lưu thay đổi"); toastError(error); }
        });
    }

    private void watchDirty(EditText field, boolean[] dirty) {
        field.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { dirty[0] = true; }
            @Override public void afterTextChanged(Editable s) { }
        });
    }

    private void confirmLeave(boolean dirty) {
        if (!dirty) { show(); return; }
        AlertDialog dialog = new AlertDialog.Builder(activity, R.style.CoffeeAdminPickerDialog)
                .setTitle("Có thay đổi chưa lưu")
                .setMessage("Bạn muốn thoát và bỏ các thay đổi này?")
                .setNegativeButton("Ở lại", null)
                .setPositiveButton("Thoát", (ignoredDialog, which) -> show()).create();
        dialog.setOnShowListener(ignored -> {
            AdminDialogs.applyRoundedWindow(activity, dialog);
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(OrderUi.MUTED);
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(OrderUi.COFFEE);
        });
        dialog.show();
    }

    private void addSection(LinearLayout parent, String title, String subtitle) {
        TextView heading = OrderUi.text(activity, title, 16, OrderUi.INK, true);
        LinearLayout.LayoutParams hp = OrderUi.params(-1, -2); hp.topMargin = OrderUi.dp(activity, 15); parent.addView(heading, hp);
        TextView hint = OrderUi.text(activity, subtitle, 12, OrderUi.MUTED, false);
        LinearLayout.LayoutParams sp = OrderUi.params(-1, -2); sp.topMargin = OrderUi.dp(activity, 3); parent.addView(hint, sp);
    }

    private LinearLayout issueCard(LinearLayout parent) {
        LinearLayout card = OrderUi.column(activity);
        card.setPadding(OrderUi.dp(activity, 18), OrderUi.dp(activity, 16),
                OrderUi.dp(activity, 18), OrderUi.dp(activity, 16));
        card.setBackground(OrderUi.shape(Color.WHITE, OrderUi.dp(activity, 20)));
        LinearLayout.LayoutParams params = OrderUi.params(-1, -2);
        params.bottomMargin = OrderUi.dp(activity, 14);
        parent.addView(card, params);
        return card;
    }

    private View addField(LinearLayout parent, String label, View input) {
        TextView caption = OrderUi.text(activity, label, 12, OrderUi.INK, true);
        LinearLayout.LayoutParams cp = OrderUi.params(-1, -2); cp.topMargin = OrderUi.dp(activity, 12); parent.addView(caption, cp);
        LinearLayout.LayoutParams ip = OrderUi.params(-1, -2); ip.topMargin = OrderUi.dp(activity, 5); parent.addView(input, ip);
        return caption;
    }

    private EditText input(String hint, boolean multiline) {
        EditText field = new EditText(activity); field.setHint(hint); field.setTextSize(14);
        field.setTextColor(OrderUi.INK); field.setHintTextColor(OrderUi.MUTED);
        field.setSingleLine(!multiline); field.setMinHeight(OrderUi.dp(activity, multiline ? 82 : 48));
        field.setGravity(multiline ? Gravity.TOP | Gravity.START : Gravity.CENTER_VERTICAL);
        field.setPadding(OrderUi.dp(activity, 12), OrderUi.dp(activity, 8), OrderUi.dp(activity, 12), OrderUi.dp(activity, 8));
        field.setBackground(OrderUi.shape(Color.WHITE, OrderUi.dp(activity, 11))); return field;
    }

    private Spinner spinner(String[] items) {
        Spinner spinner = new Spinner(activity); spinner.setAdapter(new ArrayAdapter<>(activity,
                android.R.layout.simple_spinner_dropdown_item, items));
        spinner.setBackground(OrderUi.shape(Color.WHITE, OrderUi.dp(activity, 11)));
        spinner.setPadding(OrderUi.dp(activity, 8), 0, OrderUi.dp(activity, 8), 0); return spinner;
    }

    private String selectedVoucherType(Spinner spinner) {
        int position = spinner.getSelectedItemPosition();
        return position >= 0 && position < VOUCHER_TYPE_CODES.length
                ? VOUCHER_TYPE_CODES[position] : VOUCHER_TYPE_CODES[0];
    }

    private TextView dateButton(Calendar calendar) {
        TextView button = OrderUi.text(activity, displayDay(calendar), 14, OrderUi.INK, false);
        button.setGravity(Gravity.CENTER_VERTICAL); button.setPadding(OrderUi.dp(activity, 12), 0, OrderUi.dp(activity, 12), 0);
        button.setBackground(OrderUi.shape(Color.WHITE, OrderUi.dp(activity, 11))); button.setMinHeight(OrderUi.dp(activity, 48)); return button;
    }
    private TextView dateButtonText(String text, boolean ignored) {
        TextView button = OrderUi.text(activity, text, 14, OrderUi.INK, false);
        button.setGravity(Gravity.CENTER_VERTICAL); button.setPadding(OrderUi.dp(activity, 12), 0, OrderUi.dp(activity, 12), 0);
        button.setBackground(OrderUi.shape(Color.WHITE, OrderUi.dp(activity, 11))); button.setMinHeight(OrderUi.dp(activity, 48));
        return button;
    }

    private String displayDay(Calendar calendar) {
        return new SimpleDateFormat("dd/MM/yyyy", new Locale("vi", "VN")).format(calendar.getTime());
    }

    private void setCalendar(Calendar calendar, String value) {
        try { calendar.setTime(new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.ROOT).parse(value)); }
        catch (Exception ignored) { }
    }
    private String serverDate(Calendar calendar) { return new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.ROOT).format(calendar.getTime()); }
    private String displayDate(String value) { return value == null || value.isEmpty() ? "—" : value.replace('T', ' ').substring(0, Math.min(value.replace('T', ' ').length(), 16)); }
    private String money(double amount) { return java.text.NumberFormat.getNumberInstance(new Locale("vi", "VN")).format(amount) + "đ"; }
    private String clean(double value) { return value == (long) value ? String.valueOf((long) value) : String.valueOf(value); }
    private double positive(EditText field) { try { return Double.parseDouble(field.getText().toString().trim()); } catch (Exception ignored) { return 0; } }
    private boolean blank(EditText field) { return field.getText().toString().trim().isEmpty(); }
    private LinearLayout formContainer() { LinearLayout box = OrderUi.column(activity); box.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 18), OrderUi.dp(activity, 20), OrderUi.dp(activity, 8)); return box; }
    private void toast(String text) { Toast.makeText(activity, text, Toast.LENGTH_SHORT).show(); }
    private void toastError(BackendApi.ApiError error) {
        String message = error == null || error.message == null ? "" : error.message.trim();
        if (message.isEmpty()) {
            message = error != null && error.statusCode > 0
                    ? "Backend từ chối yêu cầu (HTTP " + error.statusCode + ")."
                    : "Không nhận được chi tiết lỗi từ backend.";
        } else if (error != null && error.statusCode > 0) {
            message += " (HTTP " + error.statusCode + ")";
        }
        new AlertDialog.Builder(activity, R.style.CoffeeAdminPickerDialog)
                .setTitle("Không lưu được voucher")
                .setMessage(message)
                .setPositiveButton("Đã hiểu", null)
                .show();
    }
}
