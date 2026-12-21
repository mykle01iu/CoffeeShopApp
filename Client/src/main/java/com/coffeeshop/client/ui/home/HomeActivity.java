package com.coffeeshop.client.ui.home;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.fragment.app.FragmentTransaction;

import com.coffeeshop.client.R;
import com.coffeeshop.client.ui.common.FontUtils;

/** Màn hình chính chứa tab Trang chủ (HomeFragment) và tab Đặt hàng (OrderFragment) dùng chung Bottom Nav S4. */
public class HomeActivity extends AppCompatActivity {
    public static final String EXTRA_OPEN_ORDER = "extra_open_order";
    public static final String EXTRA_CATEGORY = "extra_category";

    private HomeFragment homeFragment;
    private OrderFragment orderFragment;
    private boolean showingOrder = false;
    private int bottomNavFullHeightPx = 0;

    private View navHomeIconBg;
    private ImageView navHomeIcon;
    private TextView navHomeLabel;
    private View navMenuIconBg;
    private ImageView navMenuIcon;
    private TextView navMenuLabel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        new WindowInsetsControllerCompat(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(true);

        setContentView(R.layout.activity_home);
        FontUtils.applyInter(findViewById(android.R.id.content));

        navHomeIconBg = findViewById(R.id.navHomeIconBg);
        navHomeIcon = findViewById(R.id.navHomeIcon);
        navHomeLabel = findViewById(R.id.navHomeLabel);
        navMenuIconBg = findViewById(R.id.navMenuIconBg);
        navMenuIcon = findViewById(R.id.navMenuIcon);
        navMenuLabel = findViewById(R.id.navMenuLabel);

        applyBottomNavInsets();
        setupBottomNav();

        if (savedInstanceState == null) {
            homeFragment = new HomeFragment();
            orderFragment = new OrderFragment();
            getSupportFragmentManager().beginTransaction()
                    .add(R.id.homeTabContainer, orderFragment, "order")
                    .hide(orderFragment)
                    .add(R.id.homeTabContainer, homeFragment, "home")
                    .commitNow();
        } else {
            homeFragment = (HomeFragment) getSupportFragmentManager().findFragmentByTag("home");
            orderFragment = (OrderFragment) getSupportFragmentManager().findFragmentByTag("order");
            showingOrder = savedInstanceState.getBoolean("showingOrder", false);
        }

        if (getIntent().getBooleanExtra(EXTRA_OPEN_ORDER, false)) {
            MenuCategory cat = MenuCategory.fromKey(getIntent().getStringExtra(EXTRA_CATEGORY));
            openOrder(cat);
        } else if (showingOrder) {
            openOrder(null);
        } else {
            showHome();
        }

        HomePopupDialog.showIfNeeded(this, getSupportFragmentManager());
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putBoolean("showingOrder", showingOrder);
        super.onSaveInstanceState(outState);
    }

    public void openOrder(@Nullable MenuCategory category) {
        showingOrder = true;
        if (orderFragment == null) orderFragment = new OrderFragment();
        FragmentTransaction tx = getSupportFragmentManager().beginTransaction();
        if (homeFragment != null) tx.hide(homeFragment);
        if (!orderFragment.isAdded()) tx.add(R.id.homeTabContainer, orderFragment, "order");
        else tx.show(orderFragment);
        tx.commitNowAllowingStateLoss();
        if (bottomNavFullHeightPx > 0) orderFragment.setBottomNavInsetHeight(bottomNavFullHeightPx);
        orderFragment.refreshCartBar();
        if (category != null) orderFragment.scrollToCategory(category);
        updateNavSelection(true);
    }

    public void showHome() {
        showingOrder = false;
        if (homeFragment == null) homeFragment = new HomeFragment();
        FragmentTransaction tx = getSupportFragmentManager().beginTransaction();
        if (orderFragment != null) tx.hide(orderFragment);
        if (!homeFragment.isAdded()) tx.add(R.id.homeTabContainer, homeFragment, "home");
        else tx.show(homeFragment);
        tx.commitNowAllowingStateLoss();
        updateNavSelection(false);
    }

    public void refreshOrderCartBar() {
        if (orderFragment != null) orderFragment.refreshCartBar();
    }

    private void applyBottomNavInsets() {
        View bottomNavBar = findViewById(R.id.homeBottomNavBar);
        View qrBtn = findViewById(R.id.homeQrButton);
        final int baseNavHeight = dp(72);
        final int baseQrBottom = dp(44);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content), (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            bottomNavFullHeightPx = baseNavHeight + sys.bottom;
            ViewGroup.LayoutParams nlp = bottomNavBar.getLayoutParams();
            nlp.height = bottomNavFullHeightPx;
            bottomNavBar.setLayoutParams(nlp);
            bottomNavBar.setPadding(0, 0, 0, sys.bottom);

            ViewGroup.MarginLayoutParams qlp = (ViewGroup.MarginLayoutParams) qrBtn.getLayoutParams();
            qlp.bottomMargin = baseQrBottom + sys.bottom;
            qrBtn.setLayoutParams(qlp);

            if (orderFragment != null) orderFragment.setBottomNavInsetHeight(bottomNavFullHeightPx);
            return insets;
        });
    }

    private void setupBottomNav() {
        findViewById(R.id.navHomeItem).setOnClickListener(v -> {
            if (!showingOrder && homeFragment != null) homeFragment.scrollToTop();
            else showHome();
        });
        findViewById(R.id.navMenuItem).setOnClickListener(v -> openOrder(null));
        findViewById(R.id.homeQrButton).setOnClickListener(v ->
                Toast.makeText(this, R.string.home_coming_soon, Toast.LENGTH_SHORT).show());
        findViewById(R.id.navOrdersItem).setOnClickListener(v ->
                startActivity(new Intent(this, OrdersActivity.class)));
        findViewById(R.id.navProfileItem).setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));
    }

    private void updateNavSelection(boolean orderActive) {
        int activeColor = ContextCompat.getColor(this, R.color.mm_order_accent);
        int inactiveColor = ContextCompat.getColor(this, R.color.mm_order_body);

        navHomeIconBg.setBackgroundResource(orderActive ? 0 : R.drawable.bg_mm_nav_pill);
        navHomeIcon.setColorFilter(orderActive ? inactiveColor : activeColor);
        navHomeLabel.setTextColor(orderActive ? inactiveColor : activeColor);
        navHomeLabel.setTypeface(FontUtils.beVietnamPro(this, orderActive ? 400 : 700));

        navMenuIconBg.setBackgroundResource(orderActive ? R.drawable.bg_mm_nav_pill : 0);
        navMenuIcon.setColorFilter(orderActive ? activeColor : inactiveColor);
        navMenuLabel.setTextColor(orderActive ? activeColor : inactiveColor);
        navMenuLabel.setTypeface(FontUtils.beVietnamPro(this, orderActive ? 700 : 400));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
