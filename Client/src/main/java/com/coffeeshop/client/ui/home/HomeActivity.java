package com.coffeeshop.client.ui.home;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.coffeeshop.client.R;
import com.coffeeshop.client.catalog.data.CatalogStore;
import com.coffeeshop.client.catalog.data.ProductRepository;
import com.coffeeshop.client.catalog.model.Product;
import com.coffeeshop.client.catalog.ui.ProductDetailActivity;
import com.coffeeshop.client.data.AddressRepository;
import com.coffeeshop.client.data.CartRepository;
import com.coffeeshop.client.data.remote.ApiClient;
import com.coffeeshop.client.data.remote.dto.UserProfileDto;
import com.coffeeshop.client.data.session.SessionManager;
import com.coffeeshop.client.model.Address;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.NetworkUtils;
import com.coffeeshop.client.ui.common.Snack;
import com.coffeeshop.client.ui.common.UiGuard;
import com.coffeeshop.client.ui.home.adapter.HomeBannerAdapter;
import com.coffeeshop.client.ui.home.adapter.HomeDrinkAdapter;
import com.coffeeshop.client.ui.home.adapter.HomeStoryAdapter;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class HomeActivity extends AppCompatActivity {
    private static final long BANNER_INTERVAL_MS = 4000L;

    private NestedScrollView homeScrollView;
    private TextView tvGreeting;
    private TextView tvUserName;
    private TextView homeAddressDescription;

    private ViewPager2 bannerPager;
    private LinearLayout bannerDots;
    private HomeBannerAdapter bannerAdapter;
    private final Handler bannerHandler = new Handler(Looper.getMainLooper());
    private final Runnable bannerAutoScroll = new Runnable() {
        @Override
        public void run() {
            if (bannerPager != null && bannerAdapter != null && bannerAdapter.getRealCount() > 1) {
                bannerPager.setCurrentItem(bannerPager.getCurrentItem() + 1, true);
                bannerHandler.postDelayed(this, BANNER_INTERVAL_MS);
            }
        }
    };

    private View menuLoading;
    private View menuError;
    private View menuSections;
    private HomeDrinkAdapter bestSellerAdapter;
    private HomeDrinkAdapter forYouAdapter;
    private Product mustTryProduct;
    private boolean offlineNoticeShown;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);
        WindowInsetsControllerCompat controller = new WindowInsetsControllerCompat(getWindow(), getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(true);

        setContentView(R.layout.activity_home);
        FontUtils.applyInter(findViewById(android.R.id.content));

        homeScrollView = findViewById(R.id.homeScrollView);
        tvGreeting = findViewById(R.id.tvGreeting);
        tvUserName = findViewById(R.id.tvUserName);
        homeAddressDescription = findViewById(R.id.homeAddressDescription);

        menuLoading = findViewById(R.id.homeMenuLoading);
        menuError = findViewById(R.id.homeMenuError);
        menuSections = findViewById(R.id.homeMenuSections);

        applyWindowInsets();
        setupHeader();
        setupBanner();
        setupDeliveryRow();
        setupCategoryTiles();
        setupDrinkSections();
        setupStories();
        setupBottomNav();

        findViewById(R.id.homeMenuRetryBtn).setOnClickListener(v -> ensureCatalogLoaded());
        ensureCatalogLoaded();

        HomePopupDialog.showIfNeeded(this, getSupportFragmentManager());
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateGreetingAndUser();
        updateAddressText();
        startBannerAutoScroll();
        if (CatalogStore.isLoaded()) {
            renderDrinkSections(CatalogStore.getProducts());
        } else {
            ensureCatalogLoaded();
        }
        if (CatalogStore.isLoaded() && !NetworkUtils.isOnline(this) && !offlineNoticeShown) {
            offlineNoticeShown = true;
            Snack.show(findViewById(android.R.id.content), R.string.offline_catalog_stale, Snackbar.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onPause() {
        stopBannerAutoScroll();
        offlineNoticeShown = false;
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        stopBannerAutoScroll();
        super.onDestroy();
    }

    private void applyWindowInsets() {
        View headerContainer = findViewById(R.id.homeHeaderContainer);
        View headerLeft = findViewById(R.id.homeHeaderLeft);
        View headerRight = findViewById(R.id.homeHeaderRight);
        View bottomNavBar = findViewById(R.id.homeBottomNavBar);
        View qrBtn = findViewById(R.id.homeQrButton);

        final int baseHeaderHeight = dp(178);
        final int baseLeftTop = dp(52);
        final int baseRightTop = dp(48);
        final int baseNavHeight = dp(78);
        final int baseQrBottom = dp(46);
        final int baseScrollBottom = dp(110);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content), (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            ViewGroup.LayoutParams hlp = headerContainer.getLayoutParams();
            hlp.height = baseHeaderHeight + sys.top;
            headerContainer.setLayoutParams(hlp);

            ViewGroup.MarginLayoutParams llp = (ViewGroup.MarginLayoutParams) headerLeft.getLayoutParams();
            llp.topMargin = baseLeftTop + sys.top;
            headerLeft.setLayoutParams(llp);

            ViewGroup.MarginLayoutParams rlp = (ViewGroup.MarginLayoutParams) headerRight.getLayoutParams();
            rlp.topMargin = baseRightTop + sys.top;
            headerRight.setLayoutParams(rlp);

            ViewGroup.LayoutParams nlp = bottomNavBar.getLayoutParams();
            nlp.height = baseNavHeight + sys.bottom;
            bottomNavBar.setLayoutParams(nlp);
            bottomNavBar.setPadding(0, 0, 0, sys.bottom);

            ViewGroup.MarginLayoutParams qlp = (ViewGroup.MarginLayoutParams) qrBtn.getLayoutParams();
            qlp.bottomMargin = baseQrBottom + sys.bottom;
            qrBtn.setLayoutParams(qlp);

            homeScrollView.setPadding(0, 0, 0, baseScrollBottom + sys.bottom);
            return insets;
        });
    }

    private void setupHeader() {
        int headerRes = HomeImages.getHeaderDrawable(this);
        ImageView imgHeader = findViewById(R.id.imgHomeHeader);
        ImageView decoNoel = findViewById(R.id.decoHomeNoel);
        if (headerRes != 0) {
            imgHeader.setImageResource(headerRes);
            imgHeader.setVisibility(View.VISIBLE);
            decoNoel.setVisibility(View.GONE);
        } else {
            imgHeader.setVisibility(View.GONE);
            decoNoel.setVisibility(View.VISIBLE);
        }

        tvUserName.setTypeface(FontUtils.beVietnamPro(this, 700));
        ((TextView) findViewById(R.id.homeBrandName)).setTypeface(FontUtils.beVietnamPro(this, 700));
        ((TextView) findViewById(R.id.tvVoucherCount)).setTypeface(FontUtils.beVietnamPro(this, 700));

        findViewById(R.id.homeVoucherPill).setOnClickListener(v -> showComingSoon());
        findViewById(R.id.homeBellBtn).setOnClickListener(v -> showComingSoon());
    }

    private void updateGreetingAndUser() {
        tvGreeting.setText(GreetingProvider.getCurrentGreeting(this));
        String name = SessionManager.getName(this);
        if (name != null && !name.trim().isEmpty()) {
            tvUserName.setText(name.trim());
        } else {
            tvUserName.setText(R.string.home_guest_name);
            if (SessionManager.isLoggedIn(this) && NetworkUtils.isOnline(this)) {
                ApiClient.get(this).getMe().enqueue(new Callback<UserProfileDto>() {
                    @Override
                    public void onResponse(Call<UserProfileDto> call, Response<UserProfileDto> response) {
                        if (response.isSuccessful() && response.body() != null && response.body().name != null
                                && !response.body().name.trim().isEmpty()) {
                            String fetched = response.body().name.trim();
                            SessionManager.updateName(HomeActivity.this, fetched);
                            if (UiGuard.isAlive(HomeActivity.this)) tvUserName.setText(fetched);
                        }
                    }

                    @Override
                    public void onFailure(Call<UserProfileDto> call, Throwable t) { }
                });
            }
        }
    }

    private void setupBanner() {
        bannerPager = findViewById(R.id.homeBannerPager);
        bannerDots = findViewById(R.id.homeBannerDots);
        List<Integer> banners = HomeImages.getBanners(this);
        bannerAdapter = new HomeBannerAdapter(banners, pos -> openMenu(null));
        bannerPager.setAdapter(bannerAdapter);
        if (banners.size() > 1) {
            int mid = (Integer.MAX_VALUE / 2) - ((Integer.MAX_VALUE / 2) % banners.size());
            bannerPager.setCurrentItem(mid, false);
        }
        renderBannerDots(banners.size(), 0);
        bannerPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                if (banners.size() > 0) renderBannerDots(banners.size(), position % banners.size());
            }

            @Override
            public void onPageScrollStateChanged(int state) {
                if (state == ViewPager2.SCROLL_STATE_DRAGGING) stopBannerAutoScroll();
                else if (state == ViewPager2.SCROLL_STATE_IDLE) startBannerAutoScroll();
            }
        });
    }

    private void renderBannerDots(int count, int activeIndex) {
        bannerDots.removeAllViews();
        if (count <= 1) {
            bannerDots.setVisibility(View.GONE);
            return;
        }
        bannerDots.setVisibility(View.VISIBLE);
        for (int i = 0; i < count; i++) {
            View dot = new View(this);
            boolean active = i == activeIndex;
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    dp(active ? 18 : 6), dp(6));
            if (i > 0) params.setMarginStart(dp(6));
            dot.setLayoutParams(params);
            dot.setBackgroundResource(active ? R.drawable.bg_home_dot_active : R.drawable.bg_home_dot_inactive);
            bannerDots.addView(dot);
        }
    }

    private void startBannerAutoScroll() {
        stopBannerAutoScroll();
        if (bannerAdapter != null && bannerAdapter.getRealCount() > 1) {
            bannerHandler.postDelayed(bannerAutoScroll, BANNER_INTERVAL_MS);
        }
    }

    private void stopBannerAutoScroll() {
        bannerHandler.removeCallbacks(bannerAutoScroll);
    }

    private void setupDeliveryRow() {
        findViewById(R.id.homeAddressRow).setOnClickListener(v -> {
            Address current = AddressRepository.get(this).getDefault();
            AddressDialogs.showPicker(this, current, selected -> updateAddressText());
        });
    }

    private void updateAddressText() {
        Address defaultAddress = AddressRepository.get(this).getDefault();
        if (defaultAddress != null) {
            homeAddressDescription.setText(getString(R.string.address_home_delivery_prefix,
                    defaultAddress.street, defaultAddress.district));
        } else {
            homeAddressDescription.setText(R.string.home_delivery_placeholder);
        }
    }

    private void setupCategoryTiles() {
        findViewById(R.id.catPhinCold).setOnClickListener(v -> openMenu("phin_cold"));
        findViewById(R.id.catEspresso).setOnClickListener(v -> openMenu("espresso"));
        findViewById(R.id.catSyphon).setOnClickListener(v -> openMenu("syphon"));
        findViewById(R.id.catMoka).setOnClickListener(v -> openMenu("moka_pot"));
        findViewById(R.id.catFrench).setOnClickListener(v -> openMenu("french_press"));
        findViewById(R.id.catMatcha).setOnClickListener(v -> openMenu("matcha"));
        findViewById(R.id.catColdBrew).setOnClickListener(v -> openMenu("cold_brew"));
    }

    private void setupDrinkSections() {
        RecyclerView bestSellerRv = findViewById(R.id.productsRecyclerView);
        bestSellerRv.setLayoutManager(new LinearLayoutManager(this, RecyclerView.HORIZONTAL, false));
        HomeDrinkAdapter.Listener drinkListener = new HomeDrinkAdapter.Listener() {
            @Override
            public void onDrinkClick(Product product) {
                openProductDetail(product);
            }

            @Override
            public void onAddClick(Product product) {
                quickAddOrOpenOptions(product);
            }
        };
        bestSellerAdapter = new HomeDrinkAdapter(true, drinkListener);
        bestSellerRv.setAdapter(bestSellerAdapter);

        RecyclerView forYouRv = findViewById(R.id.homeForYouRecyclerView);
        forYouRv.setLayoutManager(new LinearLayoutManager(this, RecyclerView.HORIZONTAL, false));
        forYouAdapter = new HomeDrinkAdapter(false, drinkListener);
        forYouRv.setAdapter(forYouAdapter);

        findViewById(R.id.homeBestSellerSeeMore).setOnClickListener(v -> openMenu(null));
        findViewById(R.id.homeForYouSeeMore).setOnClickListener(v -> openMenu(null));
        findViewById(R.id.homeMustTryCard).setOnClickListener(v -> {
            if (mustTryProduct != null) openProductDetail(mustTryProduct);
        });
        findViewById(R.id.homeMustTryAddBtn).setOnClickListener(v -> {
            if (mustTryProduct != null) quickAddOrOpenOptions(mustTryProduct);
        });
    }

    private void ensureCatalogLoaded() {
        if (CatalogStore.isLoaded()) {
            renderDrinkSections(CatalogStore.getProducts());
            return;
        }
        menuLoading.setVisibility(View.VISIBLE);
        menuError.setVisibility(View.GONE);
        menuSections.setVisibility(View.GONE);

        CatalogStore.load(this, new CatalogStore.LoadCallback() {
            @Override
            public void onLoaded() {
                if (!UiGuard.isAlive(HomeActivity.this)) return;
                renderDrinkSections(CatalogStore.getProducts());
            }

            @Override
            public void onError(String message) {
                if (!UiGuard.isAlive(HomeActivity.this)) return;
                menuLoading.setVisibility(View.GONE);
                menuSections.setVisibility(View.GONE);
                menuError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void renderDrinkSections(List<Product> all) {
        List<Product> source = (all != null && !all.isEmpty()) ? all : ProductRepository.getFallbackProducts();
        menuLoading.setVisibility(View.GONE);
        menuError.setVisibility(View.GONE);
        menuSections.setVisibility(View.VISIBLE);

        bestSellerAdapter.submitList(HomeSections.getBestSellers(source));
        forYouAdapter.submitList(HomeSections.getForYou(source));

        mustTryProduct = HomeSections.getMustTry(source);
        if (mustTryProduct != null) {
            ((ImageView) findViewById(R.id.mustTryImage)).setImageResource(
                    HomeImages.resolveDrinkDrawable(this, mustTryProduct));
            ((TextView) findViewById(R.id.mustTryCategory)).setText(
                    mustTryProduct.category.toUpperCase(java.util.Locale.ROOT));
            ((TextView) findViewById(R.id.mustTryName)).setText(mustTryProduct.name);
            ((TextView) findViewById(R.id.mustTryDesc)).setText(mustTryProduct.description);
            boolean multi = HomeSections.hasMultipleSizes(mustTryProduct.name);
            ((TextView) findViewById(R.id.mustTryPrice)).setText(
                    HomeSections.formatPrice(mustTryProduct.price, multi));
        }
    }

    private void setupStories() {
        RecyclerView eventsRv = findViewById(R.id.homeEventsRecyclerView);
        eventsRv.setLayoutManager(new LinearLayoutManager(this, RecyclerView.HORIZONTAL, false));
        eventsRv.setAdapter(new HomeStoryAdapter(HomeStaticContent.getEvents(this), item -> showComingSoon()));

        RecyclerView newsRv = findViewById(R.id.homeNewsRecyclerView);
        newsRv.setLayoutManager(new LinearLayoutManager(this, RecyclerView.HORIZONTAL, false));
        newsRv.setAdapter(new HomeStoryAdapter(HomeStaticContent.getNews(this), item -> showComingSoon()));

        findViewById(R.id.homeEventsSeeMore).setOnClickListener(v -> showComingSoon());
        findViewById(R.id.homeNewsSeeMore).setOnClickListener(v -> showComingSoon());
    }

    private void setupBottomNav() {
        findViewById(R.id.navHomeItem).setOnClickListener(v -> homeScrollView.smoothScrollTo(0, 0));
        findViewById(R.id.navMenuItem).setOnClickListener(v -> openMenu(null));
        findViewById(R.id.homeQrButton).setOnClickListener(v -> showComingSoon());
        findViewById(R.id.navOrdersItem).setOnClickListener(v ->
                startActivity(new Intent(this, OrdersActivity.class)));
        findViewById(R.id.navProfileItem).setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));
    }

    private void openMenu(String categoryKey) {
        Intent intent = new Intent(this, MenuActivity.class);
        if (categoryKey != null && !categoryKey.isEmpty()) {
            intent.putExtra(MenuActivity.EXTRA_CATEGORY, categoryKey);
        }
        startActivity(intent);
    }

    private void openProductDetail(Product product) {
        startActivity(new Intent(this, ProductDetailActivity.class)
                .putExtra(ProductDetailActivity.EXTRA_PRODUCT_ID, product.id));
    }

    private void quickAddOrOpenOptions(Product product) {
        if (!CatalogStore.isLoaded()) {
            openProductDetail(product);
            return;
        }
        ProductOptionsSheet.show(this, product, null, (options, quantity) -> {
            CartRepository.ChangeResult result = CartRepository.add(this, product, options, quantity);
            if (result != CartRepository.ChangeResult.OK) {
                Snack.show(findViewById(android.R.id.content),
                        result == CartRepository.ChangeResult.LIMIT_PRODUCTS
                                ? R.string.cart_limit_products : R.string.cart_limit_quantity,
                        Snackbar.LENGTH_LONG).show();
                return;
            }
            String size = options.size == null ? getString(R.string.options_no_size) : options.size.label;
            Snack.show(findViewById(android.R.id.content),
                    getString(R.string.options_added_snackbar, product.name, size, CartRepository.totalQuantity(this)),
                    Snackbar.LENGTH_SHORT).show();
        });
    }

    private void showComingSoon() {
        Toast.makeText(this, R.string.home_coming_soon, Toast.LENGTH_SHORT).show();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
