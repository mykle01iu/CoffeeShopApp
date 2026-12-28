package com.example.myapplication.ui;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.myapplication.R;
import com.example.myapplication.auth.AccountStore;
import com.example.myapplication.auth.SessionManager;

/** Secondary admin destinations that do not belong to the main work tabs. */
public final class MoreScreen {
    private final Activity activity;
    private final Navigator navigator;
    private final AccountStore accounts;

    public MoreScreen(Activity activity, Navigator navigator, AccountStore accounts) {
        this.activity = activity;
        this.navigator = navigator;
        this.accounts = accounts;
    }

    public void show() {
        SessionManager session = new SessionManager(activity);
        String username = resolveUsername(session);
        String initial = username.isEmpty() ? "A" : username.substring(0, 1).toUpperCase(java.util.Locale.ROOT);
        boolean isAdmin = accounts.isAdmin();

        LinearLayout root = OrderUi.column(activity);
        root.setId(R.id.more_screen_root);
        OrderUi.applyBackground(root);
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        LinearLayout content = OrderUi.column(activity);
        content.setPadding(OrderUi.dp(activity, 20), OrderUi.dp(activity, 20),
                OrderUi.dp(activity, 20), OrderUi.dp(activity, 20));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        content.addView(OrderUi.text(activity, "Khác", 26, OrderUi.INK, true));
        TextView subtitle = OrderUi.text(activity, "Tài khoản và công cụ quản trị", 13,
                OrderUi.MUTED, false);
        LinearLayout.LayoutParams subtitleParams = OrderUi.params(-1, -2);
        subtitleParams.topMargin = OrderUi.dp(activity, 4);
        content.addView(subtitle, subtitleParams);

        LinearLayout profileCard = OrderUi.card(activity);
        profileCard.setOrientation(LinearLayout.HORIZONTAL);
        profileCard.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams profileParams = OrderUi.params(-1, -2);
        profileParams.topMargin = OrderUi.dp(activity, 18);
        content.addView(profileCard, profileParams);

        TextView avatar = OrderUi.text(activity, initial, 20, Color.WHITE, true);
        avatar.setGravity(Gravity.CENTER);
        avatar.setBackground(OrderUi.shape(OrderUi.COFFEE, OrderUi.dp(activity, 24)));
        profileCard.addView(avatar, new LinearLayout.LayoutParams(
                OrderUi.dp(activity, 48), OrderUi.dp(activity, 48)));

        LinearLayout profileInfo = OrderUi.column(activity);
        LinearLayout.LayoutParams infoParams = new LinearLayout.LayoutParams(0, -2, 1f);
        infoParams.leftMargin = OrderUi.dp(activity, 14);
        profileCard.addView(profileInfo, infoParams);

        profileInfo.addView(OrderUi.text(activity, username, 15, OrderUi.INK, true));
        TextView roleBadge = OrderUi.text(activity,
                isAdmin ? "Quản trị viên" : "Nhân viên", 11,
                isAdmin ? OrderUi.COFFEE : Color.rgb(39, 112, 65), true);
        roleBadge.setPadding(OrderUi.dp(activity, 10), OrderUi.dp(activity, 4),
                OrderUi.dp(activity, 10), OrderUi.dp(activity, 4));
        roleBadge.setBackground(OrderUi.shape(
                isAdmin ? Color.rgb(243, 232, 216) : Color.rgb(220, 244, 228),
                OrderUi.dp(activity, 12)));
        LinearLayout.LayoutParams badgeParams = OrderUi.params(-2, -2);
        badgeParams.topMargin = OrderUi.dp(activity, 6);
        profileInfo.addView(roleBadge, badgeParams);

        TextView sectionLabel = OrderUi.text(activity, "CÔNG CỤ QUẢN LÝ", 11, OrderUi.MUTED, true);
        LinearLayout.LayoutParams sectionParams = OrderUi.params(-1, -2);
        sectionParams.topMargin = OrderUi.dp(activity, 22);
        sectionParams.bottomMargin = OrderUi.dp(activity, 10);
        content.addView(sectionLabel, sectionParams);

        LinearLayout categoriesCard = action("▤", Color.rgb(247, 232, 216), OrderUi.COFFEE,
                "Quản lý danh mục", "Thêm, sửa, sắp xếp danh mục món");
        content.addView(categoriesCard, OrderUi.params(-1, -2));
        categoriesCard.setOnClickListener(v -> navigator.showCategoryManagement());

        if (isAdmin) {
            LinearLayout vouchers = action("%", Color.rgb(247, 232, 216), OrderUi.COFFEE,
                    "Quản lý voucher", "Tạo ưu đãi, theo dõi lượt dùng và tặng khách hàng");
            LinearLayout.LayoutParams voucherParams = OrderUi.params(-1, -2);
            voucherParams.topMargin = OrderUi.dp(activity, 10);
            content.addView(vouchers, voucherParams);
            vouchers.setOnClickListener(v -> navigator.showVoucherManagement());
        }

        if (isAdmin) {
            LinearLayout events = action("✦", Color.rgb(247, 232, 216), OrderUi.COFFEE,
                    "Tạo sự kiện", "Đăng sự kiện và tin tuyển dụng lên ứng dụng");
            LinearLayout.LayoutParams eventsParams = OrderUi.params(-1, -2);
            eventsParams.topMargin = OrderUi.dp(activity, 10);
            content.addView(events, eventsParams);
            events.setOnClickListener(v -> navigator.showCreateEvent());
        }

        if (isAdmin) {
            LinearLayout users = action("●", Color.rgb(220, 244, 228), Color.rgb(39, 112, 65),
                    "Khách hàng", "Xem thông tin và số đơn của khách hàng");
            LinearLayout.LayoutParams usersParams = OrderUi.params(-1, -2);
            usersParams.topMargin = OrderUi.dp(activity, 10);
            content.addView(users, usersParams);
            users.setOnClickListener(v -> navigator.showUsers());
        }

        TextView logout = OrderUi.text(activity, "Đăng xuất", 15, Color.rgb(160, 54, 48), true);
        logout.setGravity(Gravity.CENTER);
        logout.setPadding(0, OrderUi.dp(activity, 14), 0, OrderUi.dp(activity, 14));
        GradientDrawable logoutBg = new GradientDrawable();
        logoutBg.setColor(Color.rgb(252, 226, 224));
        logoutBg.setCornerRadius(OrderUi.dp(activity, 16));
        logoutBg.setStroke(OrderUi.dp(activity, 1), Color.rgb(245, 199, 195));
        logout.setBackground(logoutBg);
        LinearLayout.LayoutParams logoutParams = OrderUi.params(-1, -2);
        logoutParams.setMargins(OrderUi.dp(activity, 20), 0, OrderUi.dp(activity, 20),
                OrderUi.dp(activity, 14));
        root.addView(logout, logoutParams);
        UiMotion.attachPressFeedback(logout, 0.96f);
        logout.setOnClickListener(v -> confirmLogout());
        AdminTabBar.setContent(activity, root);
    }

    private LinearLayout action(String symbol, int badgeBg, int badgeFg,
                                String title, String detail) {
        LinearLayout item = OrderUi.row(activity);
        item.setPadding(OrderUi.dp(activity, 14), OrderUi.dp(activity, 14),
                OrderUi.dp(activity, 14), OrderUi.dp(activity, 14));
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(Color.WHITE);
        cardBg.setCornerRadius(OrderUi.dp(activity, 18));
        cardBg.setStroke(OrderUi.dp(activity, 1), Color.rgb(240, 232, 225));
        item.setBackground(cardBg);

        TextView iconBadge = OrderUi.text(activity, symbol, 16, badgeFg, true);
        iconBadge.setGravity(Gravity.CENTER);
        iconBadge.setBackground(OrderUi.shape(badgeBg, OrderUi.dp(activity, 14)));
        item.addView(iconBadge, new LinearLayout.LayoutParams(
                OrderUi.dp(activity, 42), OrderUi.dp(activity, 42)));

        LinearLayout texts = OrderUi.column(activity);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(0, -2, 1f);
        textParams.leftMargin = OrderUi.dp(activity, 12);
        textParams.rightMargin = OrderUi.dp(activity, 8);
        item.addView(texts, textParams);

        texts.addView(OrderUi.text(activity, title, 15, OrderUi.INK, true));
        TextView detailView = OrderUi.text(activity, detail, 12, OrderUi.MUTED, false);
        LinearLayout.LayoutParams detailParams = OrderUi.params(-1, -2);
        detailParams.topMargin = OrderUi.dp(activity, 3);
        texts.addView(detailView, detailParams);

        TextView chevron = OrderUi.text(activity, "›", 22, OrderUi.MUTED, false);
        item.addView(chevron);
        item.setClickable(true);
        item.setFocusable(true);
        UiMotion.attachPressFeedback(item, 0.98f);
        return item;
    }

    private String resolveUsername(SessionManager session) {
        String name = session.getName();
        if (name != null && !name.trim().isEmpty()) {
            return name.trim();
        }
        String email = session.getEmail();
        if (email != null && !email.trim().isEmpty()) {
            int atIndex = email.indexOf('@');
            return atIndex > 0 ? email.substring(0, atIndex).trim() : email.trim();
        }
        return "admin";
    }

    private void confirmLogout() {
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle("Đăng xuất")
                .setMessage("Bạn có chắc muốn đăng xuất khỏi tài khoản hiện tại?")
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Đăng xuất", (d, which) -> navigator.logout())
                .create();
        dialog.setOnShowListener(ignored -> {
            AdminDialogs.applyRoundedWindow(activity, dialog);
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Color.rgb(160, 54, 48));
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(OrderUi.MUTED);
        });
        dialog.show();
    }
}
