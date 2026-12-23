package com.coffeeshop.client.ui.home;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.MotionEvent;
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
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.remote.ApiClient;
import com.coffeeshop.client.data.remote.dto.UserProfileDto;
import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.loyalty.LoyaltyStore;
import com.coffeeshop.client.loyalty.RemoteLoyaltySync;
import com.coffeeshop.client.ui.auth.EmailLoginActivity;
import com.coffeeshop.client.ui.common.AvatarProvider;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.LocaleHelper;
import com.coffeeshop.client.ui.common.NetworkUtils;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Màn hình chính chứa 4 tab (Trang chủ, Đặt hàng, Ưu đãi, Khác) dùng chung Bottom Nav tone nâu be. */
public class HomeActivity extends AppCompatActivity {
    public static final String EXTRA_OPEN_ORDER = "extra_open_order";
    public static final String EXTRA_OPEN_DEALS = "extra_open_deals";
    public static final String EXTRA_OPEN_HOME = "extra_open_home";
    public static final String EXTRA_CATEGORY = "extra_category";

    private static final int TAB_HOME = 0;
    private static final int TAB_ORDER = 1;
    private static final int TAB_DEALS = 2;
    private static final int TAB_MORE = 3;

    private HomeFragment homeFragment;
    private OrderFragment orderFragment;
    private DealsFragment dealsFragment;
    private MoreFragment moreFragment;
    private int currentTab = TAB_HOME;
    private int bottomNavFullHeightPx = 0;

    private ImageView navHomeIcon, navMenuIcon, navOrdersIcon, navProfileIcon;
    private TextView navHomeLabel, navMenuLabel, navOrdersLabel, navProfileLabel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        LocaleHelper.applySavedLocale(this);
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        new WindowInsetsControllerCompat(getWindow(), getWindow().getDecorView())
                .setAppearanceLightStatusBars(true);

        setContentView(R.layout.activity_home);
        FontUtils.applyInter(findViewById(android.R.id.content));

        navHomeIcon = findViewById(R.id.navHomeIcon);
        navHomeLabel = findViewById(R.id.navHomeLabel);
        navMenuIcon = findViewById(R.id.navMenuIcon);
        navMenuLabel = findViewById(R.id.navMenuLabel);
        navOrdersIcon = findViewById(R.id.navOrdersIcon);
        navOrdersLabel = findViewById(R.id.navOrdersLabel);
        navProfileIcon = findViewById(R.id.navProfileIcon);
        navProfileLabel = findViewById(R.id.navProfileLabel);

        applyBottomNavInsets();
        setupBottomNav();

        if (savedInstanceState == null) {
            homeFragment = new HomeFragment();
            orderFragment = new OrderFragment();
            dealsFragment = new DealsFragment();
            moreFragment = new MoreFragment();
            getSupportFragmentManager().beginTransaction()
                    .add(R.id.homeTabContainer, orderFragment, "order").hide(orderFragment)
                    .add(R.id.homeTabContainer, dealsFragment, "deals").hide(dealsFragment)
                    .add(R.id.homeTabContainer, moreFragment, "more").hide(moreFragment)
                    .add(R.id.homeTabContainer, homeFragment, "home")
                    .commitNow();
        } else {
            homeFragment = (HomeFragment) getSupportFragmentManager().findFragmentByTag("home");
            orderFragment = (OrderFragment) getSupportFragmentManager().findFragmentByTag("order");
            dealsFragment = (DealsFragment) getSupportFragmentManager().findFragmentByTag("deals");
            moreFragment = (MoreFragment) getSupportFragmentManager().findFragmentByTag("more");
            currentTab = savedInstanceState.getInt("currentTab", TAB_HOME);
        }

        if (getIntent().getBooleanExtra(EXTRA_OPEN_ORDER, false)) {
            MenuCategory cat = MenuCategory.fromKey(getIntent().getStringExtra(EXTRA_CATEGORY));
            openOrder(cat);
        } else if (getIntent().getBooleanExtra(EXTRA_OPEN_DEALS, false)) {
            openDeals(false);
        } else if (getIntent().getBooleanExtra(EXTRA_OPEN_HOME, false)) {
            showHome();
        } else if (currentTab == TAB_ORDER) {
            openOrder(null);
        } else if (currentTab == TAB_DEALS) {
            openDeals(false);
        } else if (currentTab == TAB_MORE) {
            openMore();
        } else {
            showHome();
        }

        HomePopupDialog.showIfNeeded(this, getSupportFragmentManager());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent != null && intent.getBooleanExtra(EXTRA_OPEN_ORDER, false)) {
            MenuCategory cat = MenuCategory.fromKey(intent.getStringExtra(EXTRA_CATEGORY));
            openOrder(cat);
        } else if (intent != null && intent.getBooleanExtra(EXTRA_OPEN_DEALS, false)) {
            openDeals(false);
        } else if (intent != null && intent.getBooleanExtra(EXTRA_OPEN_HOME, false)) {
            showHome();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        outState.putInt("currentTab", currentTab);
        super.onSaveInstanceState(outState);
    }

    public void showHome() {
        if (homeFragment == null) homeFragment = new HomeFragment();
        switchTab(TAB_HOME, homeFragment, "home");
    }

    public void openOrder(@Nullable MenuCategory category) {
        if (orderFragment == null) orderFragment = new OrderFragment();
        switchTab(TAB_ORDER, orderFragment, "order");
        if (bottomNavFullHeightPx > 0) orderFragment.setBottomNavInsetHeight(bottomNavFullHeightPx);
        orderFragment.refreshCartBar();
        if (category != null) orderFragment.scrollToCategory(category);
    }

    public void openDeals(boolean openBeansSegment) {
        if (dealsFragment == null) dealsFragment = new DealsFragment();
        switchTab(TAB_DEALS, dealsFragment, "deals");
        if (bottomNavFullHeightPx > 0) dealsFragment.setBottomNavInsetHeight(bottomNavFullHeightPx);
        if (openBeansSegment) dealsFragment.openBeansSegment();
    }

    public void openMore() {
        if (moreFragment == null) moreFragment = new MoreFragment();
        switchTab(TAB_MORE, moreFragment, "more");
        if (bottomNavFullHeightPx > 0) moreFragment.setBottomNavInsetHeight(bottomNavFullHeightPx);
    }

    private void switchTab(int targetTab, Fragment target, String tag) {
        currentTab = targetTab;
        FragmentTransaction tx = getSupportFragmentManager().beginTransaction();
        if (homeFragment != null && homeFragment != target) tx.hide(homeFragment);
        if (orderFragment != null && orderFragment != target) tx.hide(orderFragment);
        if (dealsFragment != null && dealsFragment != target) tx.hide(dealsFragment);
        if (moreFragment != null && moreFragment != target) tx.hide(moreFragment);
        if (!target.isAdded()) tx.add(R.id.homeTabContainer, target, tag);
        else tx.show(target);
        tx.commitNowAllowingStateLoss();
        updateNavSelection(targetTab);
    }

    public void refreshOrderCartBar() {
        if (orderFragment != null) orderFragment.refreshCartBar();
    }

    public void refreshLoyaltyViews() {
        refreshNavAvatar();
        if (moreFragment != null && moreFragment.isAdded()) {
            moreFragment.refreshFromSync();
        }
    }

    private void applyBottomNavInsets() {
        View bottomNavBar = findViewById(R.id.homeBottomNavBar);
        View avatarBtn = findViewById(R.id.homeCenterAvatarContainer);
        final int baseNavHeight = dp(72);
        final int baseAvatarBottom = dp(36);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content), (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            bottomNavFullHeightPx = baseNavHeight + sys.bottom;
            ViewGroup.LayoutParams nlp = bottomNavBar.getLayoutParams();
            nlp.height = bottomNavFullHeightPx;
            bottomNavBar.setLayoutParams(nlp);
            bottomNavBar.setPadding(0, 0, 0, sys.bottom);

            if (avatarBtn != null) {
                ViewGroup.MarginLayoutParams alp = (ViewGroup.MarginLayoutParams) avatarBtn.getLayoutParams();
                alp.bottomMargin = baseAvatarBottom + sys.bottom;
                avatarBtn.setLayoutParams(alp);
            }

            if (orderFragment != null) orderFragment.setBottomNavInsetHeight(bottomNavFullHeightPx);
            if (dealsFragment != null) dealsFragment.setBottomNavInsetHeight(bottomNavFullHeightPx);
            if (moreFragment != null) moreFragment.setBottomNavInsetHeight(bottomNavFullHeightPx);
            return insets;
        });
    }

    private void setupBottomNav() {
        findViewById(R.id.navHomeItem).setOnClickListener(v -> {
            if (currentTab == TAB_HOME && homeFragment != null) homeFragment.scrollToTop();
            else showHome();
        });
        findViewById(R.id.navMenuItem).setOnClickListener(v -> openOrder(null));
        findViewById(R.id.navOrdersItem).setOnClickListener(v -> openDeals(false));
        findViewById(R.id.navProfileItem).setOnClickListener(v -> openMore());

        View avatarContainer = findViewById(R.id.homeCenterAvatarContainer);
        if (avatarContainer != null) {
            avatarContainer.setOnTouchListener((v, event) -> {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    v.animate().scaleX(0.94f).scaleY(0.94f).setDuration(120L).start();
                } else if (event.getAction() == MotionEvent.ACTION_UP
                        || event.getAction() == MotionEvent.ACTION_CANCEL) {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(120L).start();
                }
                return false;
            });
            avatarContainer.setOnClickListener(v -> {
                if (SessionManager.isLoggedIn(this)) {
                    openMore();
                } else {
                    startActivity(new Intent(this, EmailLoginActivity.class));
                }
            });
        }
        refreshNavAvatar();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshNavAvatar();
        if (SessionManager.isLoggedIn(this) && NetworkUtils.isOnline(this)) {
            RemoteLoyaltySync.syncMembershipAndVouchers(this, () -> {
                refreshNavAvatar();
                if (moreFragment != null && moreFragment.isAdded()) {
                    moreFragment.refreshFromSync();
                }
            });
            ApiClient.get(this).getMe().enqueue(new Callback<UserProfileDto>() {
                @Override
                public void onResponse(Call<UserProfileDto> call, Response<UserProfileDto> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        UserProfileDto p = response.body();
                        AvatarProvider.saveCurrentUserId(HomeActivity.this, p.id);
                        com.coffeeshop.client.data.UserRepository.cacheFromDto(HomeActivity.this, p);
                        if (p.gender != null && !p.gender.trim().isEmpty()) {
                            AvatarProvider.saveSalutationForIdAndEmail(HomeActivity.this, p.id, p.email, p.gender);
                        } else {
                            AvatarProvider.clearSalutation(HomeActivity.this, p.id, p.email);
                        }
                        if (p.avatarUrl != null && !p.avatarUrl.trim().isEmpty()) {
                            AvatarProvider.saveAvatarUrl(HomeActivity.this, p.id, p.email, p.avatarUrl);
                        }
                        refreshNavAvatar();
                    }
                }

                @Override
                public void onFailure(Call<UserProfileDto> call, Throwable t) { }
            });
        }
    }

    public void refreshNavAvatar() {
        View container = findViewById(R.id.homeCenterAvatarContainer);
        View ring = findViewById(R.id.homeNavAvatarRing);
        ImageView image = findViewById(R.id.homeNavAvatarImage);
        if (container == null || ring == null || image == null) return;

        boolean loggedIn = SessionManager.isLoggedIn(this);
        container.setContentDescription(loggedIn ? "Tài khoản của bạn" : "Đăng nhập");

        int beans = LoyaltyStore.getInstance().getTierQualifyingBeans();
        int ringColor = AvatarProvider.tierRingColor(loggedIn, beans);
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.OVAL);
        gd.setColor(Color.TRANSPARENT);
        gd.setStroke(Math.round(2.5f * getResources().getDisplayMetrics().density), ringColor);
        ring.setBackground(gd);

        AvatarProvider.bindNavAvatar(
                this,
                image,
                loggedIn,
                AvatarProvider.getAvatarUrl(this),
                AvatarProvider.getSalutation(this));
    }

    public void refreshCenterCartBadge() {
    }

    private void updateNavSelection(int tab) {
        int activeColor = ContextCompat.getColor(this, R.color.mm_brown_accent);
        int inactiveColor = ContextCompat.getColor(this, R.color.mm_brown_nav_inactive);

        boolean home = tab == TAB_HOME;
        boolean order = tab == TAB_ORDER;
        boolean deals = tab == TAB_DEALS;
        boolean more = tab == TAB_MORE;

        navHomeIcon.setImageResource(home ? R.drawable.ic_nav_home_active : R.drawable.ic_nav_home_line);
        navHomeLabel.setTextColor(home ? activeColor : inactiveColor);
        navHomeLabel.setTypeface(FontUtils.beVietnamPro(this, home ? 700 : 500));

        navMenuIcon.setImageResource(order ? R.drawable.ic_nav_cup_active : R.drawable.ic_nav_cup_line);
        navMenuLabel.setTextColor(order ? activeColor : inactiveColor);
        navMenuLabel.setTypeface(FontUtils.beVietnamPro(this, order ? 700 : 500));

        navOrdersIcon.setImageResource(deals ? R.drawable.ic_nav_voucher_active : R.drawable.ic_nav_voucher_line);
        navOrdersLabel.setTextColor(deals ? activeColor : inactiveColor);
        navOrdersLabel.setTypeface(FontUtils.beVietnamPro(this, deals ? 700 : 500));

        navProfileIcon.setImageResource(more ? R.drawable.ic_nav_more_active : R.drawable.ic_nav_more_line);
        navProfileLabel.setTextColor(more ? activeColor : inactiveColor);
        navProfileLabel.setTypeface(FontUtils.beVietnamPro(this, more ? 700 : 500));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
