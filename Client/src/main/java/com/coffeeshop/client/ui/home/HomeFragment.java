package com.coffeeshop.client.ui.home;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.NestedScrollView;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.bumptech.glide.Glide;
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
import com.coffeeshop.client.model.AddressFormatter;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.MmToast;
import com.coffeeshop.client.ui.common.NetworkUtils;
import com.coffeeshop.client.ui.common.Snack;
import com.coffeeshop.client.ui.home.adapter.HomeBannerAdapter;
import com.coffeeshop.client.ui.home.adapter.HomeDrinkAdapter;
import com.coffeeshop.client.ui.home.adapter.HomeStoryAdapter;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Tab Trang chủ (HomeNew). */
public class HomeFragment extends Fragment {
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

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        FontUtils.applyInter(view);

        homeScrollView = view.findViewById(R.id.homeScrollView);
        tvGreeting = view.findViewById(R.id.tvGreeting);
        tvUserName = view.findViewById(R.id.tvUserName);
        homeAddressDescription = view.findViewById(R.id.homeAddressDescription);

        menuLoading = view.findViewById(R.id.homeMenuLoading);
        menuError = view.findViewById(R.id.homeMenuError);
        menuSections = view.findViewById(R.id.homeMenuSections);

        applyInsets(view);
        setupHeader(view);
        setupBanner(view);
        setupDeliveryRow(view);
        setupCategoryTiles(view);
        setupDrinkSections(view);
        setupStories(view);

        view.findViewById(R.id.homeMenuRetryBtn).setOnClickListener(v -> ensureCatalogLoaded());
        ensureCatalogLoaded();
    }

    @Override
    public void onHiddenChanged(boolean hidden) {
        super.onHiddenChanged(hidden);
        if (!hidden) {
            updateGreetingAndUser();
            updateAddressText();
            updateHeaderCounts();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        updateGreetingAndUser();
        updateAddressText();
        updateHeaderCounts();
        startBannerAutoScroll();
        if (CatalogStore.isLoaded()) {
            renderDrinkSections(CatalogStore.getProducts());
        } else {
            ensureCatalogLoaded();
        }
    }

    @Override
    public void onPause() {
        stopBannerAutoScroll();
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        stopBannerAutoScroll();
        super.onDestroyView();
    }

    public void scrollToTop() {
        if (homeScrollView != null) homeScrollView.smoothScrollTo(0, 0);
    }

    private void applyInsets(View root) {
        View headerTop = root.findViewById(R.id.homeHeaderTopRow);
        View headerArt = root.findViewById(R.id.homeHeaderArt);
        final int padH = dp(20);
        final int padTop = dp(8);
        final int padBottom = dp(6);
        final int artBaseTop = dp(66);
        final int baseScrollBottom = dp(110);

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            headerTop.setPadding(padH, sys.top + padTop, padH, padBottom);
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) headerArt.getLayoutParams();
            lp.topMargin = sys.top + artBaseTop;
            headerArt.setLayoutParams(lp);
            homeScrollView.setPadding(0, 0, 0, baseScrollBottom + sys.bottom);
            return insets;
        });
    }

    private void setupHeader(View root) {
        int headerRes = HomeImages.getHeaderDrawable(requireContext());
        ImageView imgHeader = root.findViewById(R.id.imgHomeHeader);
        ImageView decoNoel = root.findViewById(R.id.decoHomeNoel);
        if (headerRes != 0) {
            Glide.with(this).load(headerRes).into(imgHeader);
            imgHeader.setVisibility(View.VISIBLE);
            decoNoel.setVisibility(View.GONE);
        } else {
            imgHeader.setVisibility(View.GONE);
            decoNoel.setVisibility(View.VISIBLE);
        }

        tvUserName.setTypeface(FontUtils.beVietnamPro(requireContext(), 700));
        ((TextView) root.findViewById(R.id.homeBrandName)).setTypeface(FontUtils.beVietnamPro(requireContext(), 700));
        ((TextView) root.findViewById(R.id.tvVoucherCount)).setTypeface(FontUtils.beVietnamPro(requireContext(), 700));

        root.findViewById(R.id.homeVoucherPill).setOnClickListener(v -> {
            if (getActivity() instanceof HomeActivity) {
                ((HomeActivity) getActivity()).openDeals(false);
            } else {
                showComingSoon();
            }
        });
        root.findViewById(R.id.homeBellBtn).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NotificationActivity.class)));
    }

    private void updateHeaderCounts() {
        if (getView() == null || !isAdded()) return;
        TextView bellBadge = getView().findViewById(R.id.tvBellBadge);
        if (bellBadge != null) {
            com.coffeeshop.client.data.RemoteNotificationRepository notifRepo =
                    new com.coffeeshop.client.data.RemoteNotificationRepository(requireContext());
            boolean loggedInOnline = SessionManager.isLoggedIn(requireContext()) && NetworkUtils.isOnline(requireContext());
            if (!loggedInOnline || notifRepo.hasCachedRemoteUnreadCount()) {
                int unread = notifRepo.getEffectiveUnreadCount();
                String badge = com.coffeeshop.client.data.NotificationDateHelper.formatBadgeCount(unread);
                bellBadge.setVisibility(badge.isEmpty() ? View.GONE : View.VISIBLE);
                bellBadge.setText(badge);
            }
            notifRepo.syncFromServer(() -> {
                if (getView() == null || !isAdded()) return;
                if (!SessionManager.isLoggedIn(requireContext()) || !NetworkUtils.isOnline(requireContext())) {
                    int synced = notifRepo.getEffectiveUnreadCount();
                    String syncedBadge = com.coffeeshop.client.data.NotificationDateHelper.formatBadgeCount(synced);
                    bellBadge.setVisibility(syncedBadge.isEmpty() ? View.GONE : View.VISIBLE);
                    bellBadge.setText(syncedBadge);
                }
            });
            com.coffeeshop.client.data.RemoteNotificationRepository.setOnPendingUpdatesSettled(() -> {
                if (isAdded() && getActivity() != null) {
                    getActivity().runOnUiThread(this::fetchRemoteUnreadBadge);
                }
            });
            fetchRemoteUnreadBadge();
        }
        TextView voucherCount = getView().findViewById(R.id.tvVoucherCount);
        if (voucherCount != null) {
            int active = com.coffeeshop.client.data.VoucherRepository
                    .getVouchersByStatus(com.coffeeshop.client.model.VoucherStatus.ACTIVE).size();
            voucherCount.setText(String.valueOf(active));
        }
    }

    private void fetchRemoteUnreadBadge() {
        if (getView() == null || !isAdded()) return;
        TextView bellBadge = getView().findViewById(R.id.tvBellBadge);
        if (bellBadge == null) return;
        if (com.coffeeshop.client.data.RemoteNotificationRepository.hasPendingUpdates()) return;
        if (!SessionManager.isLoggedIn(requireContext()) || !NetworkUtils.isOnline(requireContext())) return;
        ApiClient.get(requireContext()).getUnreadNotificationCount()
                .enqueue(new Callback<com.coffeeshop.client.data.remote.dto.NotificationDtos.UnreadCountDto>() {
                    @Override
                    public void onResponse(
                            Call<com.coffeeshop.client.data.remote.dto.NotificationDtos.UnreadCountDto> call,
                            Response<com.coffeeshop.client.data.remote.dto.NotificationDtos.UnreadCountDto> response) {
                        if (getView() == null || !isAdded() || !response.isSuccessful() || response.body() == null) {
                            return;
                        }
                        if (com.coffeeshop.client.data.RemoteNotificationRepository.hasPendingUpdates()) {
                            return;
                        }
                        long c = Math.max(response.body().unreadCount, response.body().count);
                        int countInt = (int) Math.min(Integer.MAX_VALUE, Math.max(0L, c));
                        new com.coffeeshop.client.data.RemoteNotificationRepository(requireContext())
                                .setCachedRemoteUnreadCount(countInt);
                        String remoteBadge = com.coffeeshop.client.data.NotificationDateHelper.formatBadgeCount(countInt);
                        bellBadge.setVisibility(remoteBadge.isEmpty() ? View.GONE : View.VISIBLE);
                        bellBadge.setText(remoteBadge);
                    }

                    @Override
                    public void onFailure(
                            Call<com.coffeeshop.client.data.remote.dto.NotificationDtos.UnreadCountDto> call,
                            Throwable t) { }
                });
    }

    private void updateGreetingAndUser() {
        if (!isAdded()) return;
        tvGreeting.setText(GreetingProvider.getCurrentGreeting(requireContext()));
        String name = SessionManager.getName(requireContext());
        if (name != null && !name.trim().isEmpty()) {
            tvUserName.setText(name.trim());
        } else {
            tvUserName.setText(R.string.home_guest_name);
            if (SessionManager.isLoggedIn(requireContext()) && NetworkUtils.isOnline(requireContext())) {
                ApiClient.get(requireContext()).getMe().enqueue(new Callback<UserProfileDto>() {
                    @Override
                    public void onResponse(Call<UserProfileDto> call, Response<UserProfileDto> response) {
                        if (isAdded() && response.isSuccessful() && response.body() != null
                                && response.body().name != null && !response.body().name.trim().isEmpty()) {
                            String fetched = response.body().name.trim();
                            SessionManager.updateName(requireContext(), fetched);
                            tvUserName.setText(fetched);
                        }
                    }

                    @Override
                    public void onFailure(Call<UserProfileDto> call, Throwable t) { }
                });
            }
        }
    }

    private void setupBanner(View root) {
        bannerPager = root.findViewById(R.id.homeBannerPager);
        bannerDots = root.findViewById(R.id.homeBannerDots);
        List<Integer> banners = HomeImages.getBanners(requireContext());
        bannerAdapter = new HomeBannerAdapter(banners, pos -> openOrder(null));
        bannerPager.setAdapter(bannerAdapter);
        if (banners.size() > 1) {
            int mid = (Integer.MAX_VALUE / 2) - ((Integer.MAX_VALUE / 2) % banners.size());
            bannerPager.setCurrentItem(mid, false);
        }
        renderBannerDots(banners.size(), 0);
        bannerPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                if (!banners.isEmpty()) renderBannerDots(banners.size(), position % banners.size());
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
            View dot = new View(requireContext());
            boolean active = i == activeIndex;
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(active ? 18 : 6), dp(6));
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

    private void setupDeliveryRow(View root) {
        root.findViewById(R.id.homeAddressRow).setOnClickListener(v -> {
            Address current = AddressRepository.get(requireContext()).getSelected();
            AddressDialogs.showPicker(requireActivity(), current, selected -> updateAddressText());
        });
        AddressRepository.get(requireContext()).syncFromServer(requireContext(), this::updateAddressText);
    }

    private void updateAddressText() {
        if (!isAdded() || homeAddressDescription == null) return;
        Address def = AddressRepository.get(requireContext()).getSelected();
        if (def != null) {
            homeAddressDescription.setText(getString(R.string.address_delivery_prefix_formatted, AddressFormatter.format(def)));
        } else {
            homeAddressDescription.setText(R.string.home_delivery_placeholder);
        }
    }

    private void setupCategoryTiles(View root) {
        root.findViewById(R.id.catPhinCold).setOnClickListener(v -> openOrder(MenuCategory.PHIN));
        root.findViewById(R.id.catEspresso).setOnClickListener(v -> openOrder(MenuCategory.MAY));
        root.findViewById(R.id.catSyphon).setOnClickListener(v -> openOrder(MenuCategory.SYPHON));
        root.findViewById(R.id.catMoka).setOnClickListener(v -> openOrder(MenuCategory.MOKA));
        root.findViewById(R.id.catFrench).setOnClickListener(v -> openOrder(MenuCategory.FRENCH));
        root.findViewById(R.id.catMatcha).setOnClickListener(v -> openOrder(MenuCategory.MATCHA));
        root.findViewById(R.id.catColdBrew).setOnClickListener(v -> openOrder(MenuCategory.COLD_BREW));
    }

    private void setupDrinkSections(View root) {
        RecyclerView bestSellerRv = root.findViewById(R.id.productsRecyclerView);
        bestSellerRv.setLayoutManager(new LinearLayoutManager(requireContext(), RecyclerView.HORIZONTAL, false));
        HomeDrinkAdapter.Listener drinkListener = new HomeDrinkAdapter.Listener() {
            @Override public void onDrinkClick(Product product) { openProductDetail(product); }
            @Override public void onAddClick(Product product) { quickAddOrOpenOptions(product); }
        };
        bestSellerAdapter = new HomeDrinkAdapter(true, drinkListener);
        bestSellerRv.setAdapter(bestSellerAdapter);

        RecyclerView forYouRv = root.findViewById(R.id.homeForYouRecyclerView);
        forYouRv.setLayoutManager(new LinearLayoutManager(requireContext(), RecyclerView.HORIZONTAL, false));
        forYouAdapter = new HomeDrinkAdapter(false, drinkListener);
        forYouRv.setAdapter(forYouAdapter);

        root.findViewById(R.id.homeBestSellerSeeMore).setOnClickListener(v -> openOrder(null));
        root.findViewById(R.id.homeForYouSeeMore).setOnClickListener(v -> openOrder(null));
        root.findViewById(R.id.homeMustTryCard).setOnClickListener(v -> {
            if (mustTryProduct != null) openProductDetail(mustTryProduct);
        });
        root.findViewById(R.id.homeMustTryAddBtn).setOnClickListener(v -> {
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

        CatalogStore.load(requireContext(), new CatalogStore.LoadCallback() {
            @Override
            public void onLoaded() {
                if (isAdded()) renderDrinkSections(CatalogStore.getProducts());
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                menuLoading.setVisibility(View.GONE);
                menuSections.setVisibility(View.GONE);
                menuError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void renderDrinkSections(List<Product> all) {
        if (!isAdded() || getView() == null) return;
        List<Product> source = all != null ? all : java.util.Collections.emptyList();
        menuLoading.setVisibility(View.GONE);
        menuError.setVisibility(View.GONE);
        menuSections.setVisibility(View.VISIBLE);

        bestSellerAdapter.submitList(HomeSections.getBestSellers(source));
        forYouAdapter.submitList(HomeSections.getForYou(source));

        mustTryProduct = HomeSections.getMustTry(source);
        if (mustTryProduct != null) {
            View root = getView();
            HomeImages.bindDrinkImage(root.findViewById(R.id.mustTryImage), mustTryProduct);
            ((TextView) root.findViewById(R.id.mustTryCategory)).setText(
                    mustTryProduct.category.toUpperCase(java.util.Locale.ROOT));
            ((TextView) root.findViewById(R.id.mustTryName)).setText(mustTryProduct.name);
            TextView mustTryDesc = root.findViewById(R.id.mustTryDesc);
            String desc = mustTryProduct.description != null ? mustTryProduct.description.trim() : "";
            mustTryDesc.setText(desc);
            mustTryDesc.setVisibility(desc.isEmpty() ? View.GONE : View.VISIBLE);
            ((TextView) root.findViewById(R.id.mustTryPrice)).setText(
                    HomeSections.formatPrice(mustTryProduct.price, false));
        }
    }

    private void setupStories(View root) {
        RecyclerView eventsRv = root.findViewById(R.id.homeEventsRecyclerView);
        eventsRv.setLayoutManager(new LinearLayoutManager(requireContext(), RecyclerView.HORIZONTAL, false));
        eventsRv.setAdapter(new HomeStoryAdapter(java.util.Collections.emptyList(), this::showStoryDetail));

        RecyclerView newsRv = root.findViewById(R.id.homeNewsRecyclerView);
        newsRv.setLayoutManager(new LinearLayoutManager(requireContext(), RecyclerView.HORIZONTAL, false));
        newsRv.setAdapter(new HomeStoryAdapter(HomeStaticContent.getRecruitmentItems(), this::showStoryDetail));

        root.findViewById(R.id.homeEventsSeeMore).setOnClickListener(v -> showComingSoon());
        root.findViewById(R.id.homeNewsSeeMore).setOnClickListener(v -> showComingSoon());

        if (com.coffeeshop.client.ui.common.NetworkUtils.isOnline(requireContext())) {
            com.coffeeshop.client.data.remote.ApiClient.get(requireContext())
                    .getHome()
                    .enqueue(new retrofit2.Callback<com.coffeeshop.client.data.remote.dto.HomeDtos.HomeResponseDto>() {
                        @Override
                        public void onResponse(
                                retrofit2.Call<com.coffeeshop.client.data.remote.dto.HomeDtos.HomeResponseDto> call,
                                retrofit2.Response<com.coffeeshop.client.data.remote.dto.HomeDtos.HomeResponseDto> response) {
                            if (!isAdded() || getView() == null || !response.isSuccessful() || response.body() == null) {
                                return;
                            }
                            com.coffeeshop.client.data.remote.dto.HomeDtos.HomeResponseDto body = response.body();
                            eventsRv.setAdapter(new HomeStoryAdapter(
                                    HomeStaticContent.fromPosts(body.events, true), HomeFragment.this::showStoryDetail));
                            java.util.List<HomeStaticContent.StoryItem> newsItems =
                                    HomeStaticContent.fromPosts(body.news, false);
                            if (newsItems.isEmpty()) {
                                newsItems = HomeStaticContent.getRecruitmentItems();
                            }
                            newsRv.setAdapter(new HomeStoryAdapter(
                                    newsItems, HomeFragment.this::showStoryDetail));
                        }

                        @Override
                        public void onFailure(
                                retrofit2.Call<com.coffeeshop.client.data.remote.dto.HomeDtos.HomeResponseDto> call,
                                Throwable t) { }
                    });
        }
    }

    private void openOrder(@Nullable MenuCategory category) {
        if (getActivity() instanceof HomeActivity) {
            ((HomeActivity) getActivity()).openOrder(category);
        }
    }

    private void openProductDetail(Product product) {
        startActivity(new Intent(requireContext(), ProductDetailActivity.class)
                .putExtra(ProductDetailActivity.EXTRA_PRODUCT_ID, product.id));
    }

    private void quickAddOrOpenOptions(Product product) {
        if (!CatalogStore.isLoaded()) {
            openProductDetail(product);
            return;
        }
        ProductOptionsSheet.show(requireActivity(), product, null, (options, quantity) -> {
            CartRepository.ChangeResult result = CartRepository.add(requireContext(), product, options, quantity);
            if (result != CartRepository.ChangeResult.OK) {
                int errRes = result == CartRepository.ChangeResult.LIMIT_PRODUCTS
                        ? R.string.cart_limit_products : R.string.cart_limit_quantity;
                MmToast.showError(getActivity(), getString(errRes), null);
                return;
            }
            if (getActivity() instanceof HomeActivity) ((HomeActivity) getActivity()).refreshOrderCartBar();
            MmToast.show(getActivity(),
                    getString(R.string.mm_toast_added_to_cart),
                    getString(R.string.mm_toast_cart_sub_format, product.name, CartRepository.totalQuantity(requireContext())),
                    R.drawable.ic_nav_cup_line,
                    getString(R.string.mm_toast_action_view),
                    () -> {
                        if (getActivity() instanceof HomeActivity) {
                            ((HomeActivity) getActivity()).openOrder(null);
                        }
                    });
        });
    }

    private void showStoryDetail(HomeStaticContent.StoryItem item) {
        if (!isAdded() || item == null) return;
        android.content.Context ctx = requireContext();
        float dp = getResources().getDisplayMetrics().density;
        com.google.android.material.bottomsheet.BottomSheetDialog dialog =
                new com.google.android.material.bottomsheet.BottomSheetDialog(ctx);

        android.widget.ScrollView scroll = new android.widget.ScrollView(ctx);
        scroll.setBackgroundColor(androidx.core.content.ContextCompat.getColor(ctx, R.color.mm_home_card));

        android.widget.LinearLayout container = new android.widget.LinearLayout(ctx);
        container.setOrientation(android.widget.LinearLayout.VERTICAL);
        int pad = Math.round(20 * dp);
        container.setPadding(pad, pad, pad, Math.round(28 * dp));

        com.google.android.material.card.MaterialCardView imgCard =
                new com.google.android.material.card.MaterialCardView(ctx);
        android.widget.LinearLayout.LayoutParams cardLp = new android.widget.LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT, Math.round(200 * dp));
        imgCard.setLayoutParams(cardLp);
        imgCard.setRadius(14 * dp);
        imgCard.setCardElevation(0f);
        imgCard.setStrokeWidth(0);

        android.widget.ImageView iv = new android.widget.ImageView(ctx);
        iv.setLayoutParams(new android.view.ViewGroup.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.MATCH_PARENT));
        iv.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        if (item.imageUrl != null && !item.imageUrl.trim().isEmpty()) {
            com.bumptech.glide.Glide.with(iv)
                    .load(item.imageUrl)
                    .placeholder(R.drawable.ic_menu)
                    .error(R.drawable.ic_menu)
                    .centerCrop()
                    .into(iv);
        } else if (item.imageRes != 0) {
            iv.setImageResource(item.imageRes);
        } else {
            iv.setImageResource(R.drawable.ic_menu);
        }
        imgCard.addView(iv);
        container.addView(imgCard);

        if (item.publishedAt != null && !item.publishedAt.isEmpty()) {
            TextView dateTv = new TextView(ctx);
            dateTv.setText(item.publishedAt);
            dateTv.setTextSize(12f);
            dateTv.setTextColor(androidx.core.content.ContextCompat.getColor(ctx, R.color.mm_home_muted));
            dateTv.setPadding(0, Math.round(12 * dp), 0, 0);
            container.addView(dateTv);
        }

        if (item.detailTitle != null && !item.detailTitle.isEmpty()) {
            TextView titleTv = new TextView(ctx);
            titleTv.setText(item.detailTitle);
            titleTv.setTextSize(18f);
            titleTv.setTypeface(FontUtils.beVietnamPro(ctx, 700));
            titleTv.setTextColor(androidx.core.content.ContextCompat.getColor(ctx, R.color.mm_home_title));
            titleTv.setPadding(0, Math.round(8 * dp), 0, 0);
            container.addView(titleTv);
        }

        String bodyText = (item.content != null && !item.content.isEmpty()) ? item.content : item.title;
        if (bodyText != null && !bodyText.isEmpty()) {
            TextView bodyTv = new TextView(ctx);
            bodyTv.setText(bodyText);
            bodyTv.setTextSize(15f);
            bodyTv.setLineSpacing(4 * dp, 1f);
            bodyTv.setTypeface(FontUtils.beVietnamPro(ctx, 500));
            bodyTv.setTextColor(androidx.core.content.ContextCompat.getColor(ctx, R.color.mm_home_title));
            bodyTv.setPadding(0, Math.round(10 * dp), 0, 0);
            container.addView(bodyTv);
        }

        com.google.android.material.button.MaterialButton closeBtn =
                new com.google.android.material.button.MaterialButton(ctx);
        android.widget.LinearLayout.LayoutParams btnLp = new android.widget.LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        btnLp.topMargin = Math.round(18 * dp);
        closeBtn.setLayoutParams(btnLp);
        closeBtn.setText("Đóng");
        closeBtn.setAllCaps(false);
        closeBtn.setCornerRadius(Math.round(12 * dp));
        closeBtn.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                androidx.core.content.ContextCompat.getColor(ctx, R.color.mm_brown_accent)));
        closeBtn.setTextColor(android.graphics.Color.WHITE);
        closeBtn.setOnClickListener(v -> dialog.dismiss());
        container.addView(closeBtn);

        scroll.addView(container);
        dialog.setContentView(scroll);
        dialog.show();
    }

    private void showComingSoon() {
        Toast.makeText(requireContext(), R.string.home_coming_soon, Toast.LENGTH_SHORT).show();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
