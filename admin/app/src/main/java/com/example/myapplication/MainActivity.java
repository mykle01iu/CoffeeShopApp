package com.example.myapplication;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.content.pm.PackageManager;
import android.os.Build;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.auth.AccountStore;
import com.example.myapplication.auth.SessionManager;
import com.example.myapplication.data.AuthApi;
import com.example.myapplication.data.BackendApi;
import com.example.myapplication.model.Category;
import com.example.myapplication.model.Order;
import com.example.myapplication.ui.DashboardScreen;
import com.example.myapplication.ui.AdminTabBar;
import com.example.myapplication.ui.LoginScreen;
import com.example.myapplication.ui.CategoryScreen;
import com.example.myapplication.ui.Navigator;
import com.example.myapplication.ui.RevenueScreen;
import com.example.myapplication.ui.ProductScreen;
import com.example.myapplication.ui.OrderScreen;
import com.example.myapplication.ui.OrderDetailScreen;
import com.example.myapplication.ui.UserDirectoryScreen;
import com.example.myapplication.ui.UiMotion;

public class MainActivity extends AppCompatActivity
        implements Navigator, LoginScreen.LocalNetworkPermissionGate {

    private static final String ACCESS_LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK";

    private SessionManager session;
    private AccountStore accounts;
    private BackendApi backendApi;
    private AuthApi authApi;
    private androidx.activity.result.ActivityResultLauncher<String> localNetworkPermissionLauncher;
    private Runnable pendingPermissionGranted;
    private Runnable pendingPermissionDenied;
    private OnBackPressedCallback backCallback;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable openLogin;
    private boolean showingOrderDetail;
    private Runnable orderDetailBackAction = this::showOrders;
    private Runnable currentBackAction = this::showDashboard;
    private Runnable subScreenBackAction;
    private int orderDetailTab = AdminTabBar.ORDERS;
    private int currentTab = -1;
    private boolean navigatingBack = false;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        localNetworkPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), granted -> {
                    Runnable callback = granted ? pendingPermissionGranted : pendingPermissionDenied;
                    pendingPermissionGranted = null;
                    pendingPermissionDenied = null;
                    if (callback != null) callback.run();
                });
        session = new SessionManager(this);
        accounts = new AccountStore(this, session);
        authApi = new AuthApi();
        backendApi = new BackendApi(session);

        backCallback = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                navigatingBack = true;
                try {
                    if (subScreenBackAction != null) {
                        Runnable action = subScreenBackAction;
                        subScreenBackAction = null;
                        action.run();
                    } else if (showingOrderDetail) {
                        showingOrderDetail = false;
                        orderDetailBackAction.run();
                    } else {
                        currentBackAction.run();
                    }
                } finally {
                    navigatingBack = false;
                }
            }
        };
        getOnBackPressedDispatcher().addCallback(this, backCallback);

        // Nếu còn session hợp lệ thì vào thẳng Dashboard, không thì về Login
        if (session.isLoggedIn()) {
            showDashboard();
        } else {
            showSplash();
        }
    }

    private void showSplash() {
        currentTab = -1;
        AdminTabBar.setUnauthenticatedContent(this, R.layout.splash, UiMotion.TransitionType.NONE);
        openLogin = this::showLoginAfterSplash;
        handler.postDelayed(openLogin, 1500);
    }

    private void showLoginAfterSplash() {
        showLogin();
    }

    @Override
    protected void onDestroy() {
        if (openLogin != null) handler.removeCallbacks(openLogin);
        super.onDestroy();
    }

    @Override
    public void showLogin() {
        currentTab = -1;
        subScreenBackAction = null;
        showingOrderDetail = false;
        backCallback.setEnabled(false);
        new LoginScreen(this, this, accounts, session, authApi, this).show();
    }

    @Override
    public void setSubScreenBack(Runnable onBack) {
        this.subScreenBackAction = onBack;
        backCallback.setEnabled(onBack != null || currentTab != AdminTabBar.OVERVIEW || showingOrderDetail);
    }

    @Override
    public void clearSubScreenBack() {
        this.subScreenBackAction = null;
    }

    private UiMotion.TransitionType tabTransition(int targetTab) {
        if (navigatingBack) return UiMotion.TransitionType.POP;
        if (currentTab < 0) return UiMotion.TransitionType.FADE;
        if (targetTab > currentTab) return UiMotion.TransitionType.TAB_NEXT;
        if (targetTab < currentTab) return UiMotion.TransitionType.TAB_PREV;
        return UiMotion.TransitionType.POP;
    }

    private UiMotion.TransitionType pushOrPopTransition() {
        return navigatingBack ? UiMotion.TransitionType.POP : UiMotion.TransitionType.PUSH;
    }

    @Override
    public void ensureLocalNetworkPermission(Runnable onGranted, Runnable onDenied) {
        if (Build.VERSION.SDK_INT < 37
                || checkSelfPermission(ACCESS_LOCAL_NETWORK) == PackageManager.PERMISSION_GRANTED) {
            onGranted.run();
            return;
        }
        pendingPermissionGranted = onGranted;
        pendingPermissionDenied = onDenied;
        localNetworkPermissionLauncher.launch(ACCESS_LOCAL_NETWORK);
    }

    @Override
    public void logout() {
        session.clear();
        showLogin();
    }

    @Override
    public void showDashboard() {
        if (!requireLogin()) return;
        subScreenBackAction = null;
        backCallback.setEnabled(false);
        showingOrderDetail = false;
        currentBackAction = this::showDashboard;
        orderDetailBackAction = this::showDashboard;
        orderDetailTab = AdminTabBar.OVERVIEW;
        AdminTabBar.setNextTransition(this, tabTransition(AdminTabBar.OVERVIEW));
        currentTab = AdminTabBar.OVERVIEW;
        new DashboardScreen(this, this, accounts, backendApi).show();
        AdminTabBar.install(this, this, AdminTabBar.OVERVIEW);
    }

    @Override
    public void showOrders() {
        if (!requireLogin()) return;
        subScreenBackAction = null;
        showingOrderDetail = false;
        currentBackAction = this::showDashboard;
        orderDetailBackAction = this::showOrders;
        orderDetailTab = AdminTabBar.ORDERS;
        backCallback.setEnabled(true);
        AdminTabBar.setNextTransition(this, tabTransition(AdminTabBar.ORDERS));
        currentTab = AdminTabBar.ORDERS;
        new OrderScreen(this, this, backendApi).show();
        AdminTabBar.install(this, this, AdminTabBar.ORDERS);
    }

    @Override
    public void showOrders(String status) {
        if (!requireLogin()) return;
        subScreenBackAction = null;
        showingOrderDetail = false;
        currentBackAction = this::showDashboard;
        orderDetailBackAction = () -> showOrders(status);
        orderDetailTab = AdminTabBar.ORDERS;
        backCallback.setEnabled(true);
        AdminTabBar.setNextTransition(this, tabTransition(AdminTabBar.ORDERS));
        currentTab = AdminTabBar.ORDERS;
        new OrderScreen(this, this, backendApi, status).show();
        AdminTabBar.install(this, this, AdminTabBar.ORDERS);
    }

    @Override
    public void showTodayOrders() {
        if (!requireLogin()) return;
        subScreenBackAction = null;
        showingOrderDetail = false;
        currentBackAction = this::showDashboard;
        orderDetailBackAction = this::showTodayOrders;
        orderDetailTab = AdminTabBar.ORDERS;
        backCallback.setEnabled(true);
        AdminTabBar.setNextTransition(this, tabTransition(AdminTabBar.ORDERS));
        currentTab = AdminTabBar.ORDERS;
        new OrderScreen(this, this, backendApi, true).show();
        AdminTabBar.install(this, this, AdminTabBar.ORDERS);
    }

    @Override
    public void showOrderDetail(Order order) {
        showOrderDetail(order, null);
    }

    @Override
    public void showOrderDetail(Order order, Runnable onBack) {
        if (!requireLogin()) return;
        subScreenBackAction = null;
        showingOrderDetail = true;
        backCallback.setEnabled(true);
        Runnable backTarget = onBack == null ? orderDetailBackAction : onBack;
        orderDetailBackAction = backTarget;
        AdminTabBar.setNextTransition(this, pushOrPopTransition());
        new OrderDetailScreen(this, this, order, backendApi, () -> {
            showingOrderDetail = false;
            navigatingBack = true;
            try { backTarget.run(); } finally { navigatingBack = false; }
        }).show();
        AdminTabBar.install(this, this, orderDetailTab);
    }

    @Override
    public void showCustomerOrderDetail(int customerId, Order order) {
        if (!requireLogin()) return;
        subScreenBackAction = null;
        showingOrderDetail = true;
        backCallback.setEnabled(true);
        Runnable backTarget = () -> showUsersWithCustomer(customerId);
        orderDetailBackAction = backTarget;
        orderDetailTab = AdminTabBar.MORE;
        AdminTabBar.setNextTransition(this, pushOrPopTransition());
        currentTab = AdminTabBar.MORE;
        new OrderDetailScreen(this, this, order, backendApi, () -> {
            showingOrderDetail = false;
            navigatingBack = true;
            try { backTarget.run(); } finally { navigatingBack = false; }
        }).show();
        AdminTabBar.install(this, this, AdminTabBar.MORE);
    }

    @Override
    public void showRevenue() {
        if (!requireLogin()) return;
        subScreenBackAction = null;
        currentBackAction = this::showDashboard;
        backCallback.setEnabled(true);
        AdminTabBar.setNextTransition(this, pushOrPopTransition());
        currentTab = AdminTabBar.OVERVIEW;
        new RevenueScreen(this, this, backendApi).show();
        AdminTabBar.install(this, this, AdminTabBar.OVERVIEW);
    }

    @Override
    public void showCategories() {
        if (!requireLogin()) return;
        subScreenBackAction = null;
        showingOrderDetail = false;
        currentBackAction = this::showDashboard;
        backCallback.setEnabled(true);
        AdminTabBar.setNextTransition(this, tabTransition(AdminTabBar.MENU));
        currentTab = AdminTabBar.MENU;
        new ProductScreen(this, this, backendApi, session, null).show();
        AdminTabBar.install(this, this, AdminTabBar.MENU);
    }

    @Override
    public void showCategoryManagement() {
        if (!requireLogin()) return;
        subScreenBackAction = null;
        showingOrderDetail = false;
        currentBackAction = this::showMore;
        backCallback.setEnabled(true);
        AdminTabBar.setNextTransition(this, pushOrPopTransition());
        currentTab = AdminTabBar.MORE;
        new CategoryScreen(this, this, backendApi, session).show();
        AdminTabBar.install(this, this, AdminTabBar.MORE);
    }

    @Override
    public void showUsers() {
        showUsersWithCustomer(-1);
    }

    @Override
    public void showCreateEvent() {
        if (!requireLogin()) return;
        if (!accounts.isAdmin()) {
            Toast.makeText(this, "Chức năng chỉ dành cho ADMIN.", Toast.LENGTH_SHORT).show();
            return;
        }
        subScreenBackAction = null;
        showingOrderDetail = false;
        currentBackAction = this::showMore;
        orderDetailBackAction = this::showMore;
        orderDetailTab = AdminTabBar.MORE;
        backCallback.setEnabled(true);
        AdminTabBar.setNextTransition(this, pushOrPopTransition());
        currentTab = AdminTabBar.MORE;
        new com.example.myapplication.ui.CreateEventScreen(this, this, backendApi).show();
        AdminTabBar.install(this, this, AdminTabBar.MORE);
    }

    @Override
    public void showVoucherManagement() {
        if (!requireLogin()) return;
        if (!accounts.isAdmin()) {
            Toast.makeText(this, "Chức năng chỉ dành cho ADMIN.", Toast.LENGTH_SHORT).show();
            return;
        }
        subScreenBackAction = null;
        showingOrderDetail = false;
        currentBackAction = this::showMore;
        orderDetailBackAction = this::showMore;
        orderDetailTab = AdminTabBar.MORE;
        backCallback.setEnabled(true);
        AdminTabBar.setNextTransition(this, pushOrPopTransition());
        currentTab = AdminTabBar.MORE;
        new com.example.myapplication.ui.VoucherManagementScreen(this, this, backendApi).show();
        AdminTabBar.install(this, this, AdminTabBar.MORE);
    }

    private void showUsersWithCustomer(int customerId) {
        if (!requireLogin()) return;
        if (!accounts.isAdmin()) {
            Toast.makeText(this, "Chức năng chỉ dành cho ADMIN.", Toast.LENGTH_SHORT).show();
            return;
        }
        subScreenBackAction = null;
        showingOrderDetail = false;
        currentBackAction = this::showMore;
        orderDetailBackAction = this::showUsers;
        orderDetailTab = AdminTabBar.MORE;
        backCallback.setEnabled(true);
        AdminTabBar.setNextTransition(this, pushOrPopTransition());
        currentTab = AdminTabBar.MORE;
        new UserDirectoryScreen(this, this, backendApi, customerId).show();
        AdminTabBar.install(this, this, AdminTabBar.MORE);
    }

    @Override
    public void showMore() {
        if (!requireLogin()) return;
        subScreenBackAction = null;
        showingOrderDetail = false;
        currentBackAction = this::showDashboard;
        orderDetailBackAction = this::showMore;
        orderDetailTab = AdminTabBar.MORE;
        backCallback.setEnabled(true);
        AdminTabBar.setNextTransition(this, tabTransition(AdminTabBar.MORE));
        currentTab = AdminTabBar.MORE;
        new com.example.myapplication.ui.MoreScreen(this, this, accounts).show();
        AdminTabBar.install(this, this, AdminTabBar.MORE);
    }

    @Override
    public void showProducts(Category category) {
        if (!requireLogin()) return;
        subScreenBackAction = null;
        showingOrderDetail = false;
        currentBackAction = this::showCategoryManagement;
        backCallback.setEnabled(true);
        AdminTabBar.setNextTransition(this, pushOrPopTransition());
        currentTab = AdminTabBar.MENU;
        new ProductScreen(this, this, backendApi, session, category,
                () -> {
                    navigatingBack = true;
                    try { showCategoryManagement(); } finally { navigatingBack = false; }
                }).show();
        AdminTabBar.install(this, this, AdminTabBar.MENU);
    }

    // Chặn mọi màn hình nội bộ khi chưa có session
    private boolean requireLogin() {
        if (session.isLoggedIn()) return true;
        Toast.makeText(this, "Vui lòng đăng nhập để tiếp tục.", Toast.LENGTH_SHORT).show();
        showLogin();
        return false;
    }
}
