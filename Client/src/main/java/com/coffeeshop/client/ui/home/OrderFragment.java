package com.coffeeshop.client.ui.home;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.coffeeshop.client.R;
import com.coffeeshop.client.catalog.data.CatalogStore;
import com.coffeeshop.client.catalog.data.ProductRepository;
import com.coffeeshop.client.catalog.model.Product;
import com.coffeeshop.client.catalog.ui.ProductDetailActivity;
import com.coffeeshop.client.data.AddressRepository;
import com.coffeeshop.client.data.CartRepository;
import com.coffeeshop.client.model.Address;
import com.coffeeshop.client.model.AddressFormatter;
import com.coffeeshop.client.model.CartItem;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.MmToast;
import com.coffeeshop.client.ui.common.Snack;
import com.coffeeshop.client.ui.home.adapter.OrderChipAdapter;
import com.coffeeshop.client.ui.home.adapter.OrderListAdapter;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

/** Màn Đặt hàng S4 (8 danh mục + thanh giỏ hàng dính đáy). */
public class OrderFragment extends Fragment {
    private View topBar;
    private EditText searchInput;
    private TextView addressText;
    private RecyclerView chipRv;
    private RecyclerView listRv;
    private TextView emptyStateView;
    private LinearLayoutManager listLm;
    private OrderChipAdapter chipAdapter;
    private OrderListAdapter listAdapter;

    private View cartBar;
    private TextView cartBadge;
    private TextView cartTotal;

    private List<CatalogStore.CategoryItem> categories = new ArrayList<>();
    private List<OrderMenuCatalog.OrderEntry> allEntries = new ArrayList<>();
    private String selectedCategoryKey;
    private String pendingCategoryKey;
    private int bottomNavHeightPx = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_order, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        FontUtils.applyInter(view);

        topBar = view.findViewById(R.id.orderTopBar);
        searchInput = view.findViewById(R.id.orderSearchInput);
        addressText = view.findViewById(R.id.orderAddressText);
        chipRv = view.findViewById(R.id.orderChipRecyclerView);
        listRv = view.findViewById(R.id.orderRecyclerView);
        emptyStateView = view.findViewById(R.id.orderEmptyState);
        cartBar = view.findViewById(R.id.orderCartBar);
        cartBadge = view.findViewById(R.id.orderCartBadge);
        cartTotal = view.findViewById(R.id.orderCartTotal);

        ((TextView) view.findViewById(R.id.orderTitle)).setTypeface(FontUtils.beVietnamPro(requireContext(), 700));

        applyInsets(view);
        setupSearch(view);
        setupAddress(view);
        setupChips();
        setupList();
        setupCartBar(view);
        loadMenu();
    }

    @Override
    public void onResume() {
        super.onResume();
        updateAddress();
        refreshCartBar();
        if (!CatalogStore.isLoaded()) {
            CatalogStore.load(requireContext(), new CatalogStore.LoadCallback() {
                @Override public void onLoaded() { if (isAdded()) loadMenu(); }
                @Override public void onError(String message) { }
            });
        }
    }

    public void setBottomNavInsetHeight(int heightPx) {
        bottomNavHeightPx = heightPx;
        if (cartBar != null) {
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) cartBar.getLayoutParams();
            lp.bottomMargin = bottomNavHeightPx;
            cartBar.setLayoutParams(lp);
        }
    }

    public void scrollToCategory(@Nullable MenuCategory category) {
        selectCategory(category != null ? category.apiKey : null);
    }

    public void selectCategory(@Nullable String categoryKey) {
        if (categoryKey == null || categoryKey.trim().isEmpty()) return;
        pendingCategoryKey = categoryKey.trim();
        if (categories.isEmpty() || chipAdapter == null || listAdapter == null) return;
        String resolved = resolveCategoryKey(pendingCategoryKey);
        if (resolved == null) return;
        selectedCategoryKey = resolved;
        pendingCategoryKey = null;
        if (searchInput != null && searchInput.getText().length() > 0) {
            searchInput.setText("");
        }
        int chipPos = chipAdapter.setSelectedCategoryKey(resolved);
        if (chipRv != null) chipRv.smoothScrollToPosition(chipPos);
        applyFilter(searchInput != null ? searchInput.getText().toString() : "");
        if (listRv != null) listRv.scrollToPosition(0);
    }

    @Nullable
    private String resolveCategoryKey(String target) {
        if (target == null || categories.isEmpty()) return null;
        String clean = target.trim().toLowerCase(java.util.Locale.ROOT);
        for (CatalogStore.CategoryItem item : categories) {
            if (item.key().equals(clean) || item.name.trim().toLowerCase(java.util.Locale.ROOT).equals(clean)) {
                return item.key();
            }
        }
        MenuCategory enumMatch = MenuCategory.fromKey(clean);
        if (enumMatch != null) {
            for (CatalogStore.CategoryItem item : categories) {
                MenuCategory itemEnum = MenuCategory.fromKey(item.key());
                if (itemEnum == null) itemEnum = MenuCategory.fromKey(item.name);
                if (itemEnum == enumMatch) return item.key();
            }
        }
        return null;
    }

    private void applyInsets(View root) {
        final int pad12 = Math.round(12 * getResources().getDisplayMetrics().density);
        final int pad6 = Math.round(6 * getResources().getDisplayMetrics().density);
        final int baseNavPx = Math.round(72 * getResources().getDisplayMetrics().density);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            topBar.setPadding(0, sys.top + pad12, 0, pad6);
            int navHeight = bottomNavHeightPx > 0 ? bottomNavHeightPx : (baseNavPx + sys.bottom);
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) cartBar.getLayoutParams();
            lp.bottomMargin = navHeight;
            cartBar.setLayoutParams(lp);
            return insets;
        });
    }

    private void setupSearch(View root) {
        root.findViewById(R.id.orderSearchBtn).setOnClickListener(v -> {
            boolean show = searchInput.getVisibility() != View.VISIBLE;
            searchInput.setVisibility(show ? View.VISIBLE : View.GONE);
            if (show) {
                searchInput.requestFocus();
            } else {
                searchInput.setText("");
                applyFilter("");
            }
        });
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilter(s.toString());
            }
            @Override public void afterTextChanged(Editable s) { }
        });
    }

    private void setupAddress(View root) {
        root.findViewById(R.id.orderAddressRow).setOnClickListener(v -> {
            Address current = AddressRepository.get(requireContext()).getSelected();
            AddressDialogs.showPicker(requireActivity(), current, selected -> updateAddress());
        });
        AddressRepository.get(requireContext()).syncFromServer(requireContext(), this::updateAddress);
    }

    private void updateAddress() {
        if (addressText == null || !isAdded()) return;
        Address def = AddressRepository.get(requireContext()).getSelected();
        if (def != null) {
            addressText.setText(getString(R.string.address_delivery_prefix_formatted, AddressFormatter.format(def)));
        } else {
            addressText.setText(R.string.home_delivery_placeholder);
        }
    }

    private void setupChips() {
        chipRv.setLayoutManager(new LinearLayoutManager(requireContext(), RecyclerView.HORIZONTAL, false));
        chipAdapter = new OrderChipAdapter((cat, pos) -> selectCategory(cat.key()));
        chipRv.setAdapter(chipAdapter);
    }

    private void setupList() {
        listLm = new LinearLayoutManager(requireContext(), RecyclerView.VERTICAL, false);
        listRv.setLayoutManager(listLm);
        listAdapter = new OrderListAdapter(new OrderListAdapter.Listener() {
            @Override
            public void onEntryClick(OrderMenuCatalog.OrderEntry entry) {
                if (entry.product != null) {
                    startActivity(new Intent(requireContext(), ProductDetailActivity.class)
                            .putExtra(ProductDetailActivity.EXTRA_PRODUCT_ID, entry.product.id));
                } else {
                    handleToppingAdd(entry);
                }
            }

            @Override
            public void onEntryAddClick(OrderMenuCatalog.OrderEntry entry) {
                if (entry.product == null || entry.isTopping) {
                    handleToppingAdd(entry);
                    return;
                }
                if (!entry.isTopping) {
                    ProductOptionsSheet.show(requireActivity(), entry.product, null, (options, quantity) -> {
                        CartRepository.ChangeResult res = CartRepository.add(requireContext(), entry.product, options, quantity);
                        if (res == CartRepository.ChangeResult.OK) {
                            refreshCartBar();
                            MmToast.show(getActivity(),
                                    getString(R.string.mm_toast_added_to_cart),
                                    getString(R.string.mm_toast_cart_sub_format,
                                            entry.product.name, CartRepository.totalQuantity(requireContext())),
                                    R.drawable.ic_nav_cup_line,
                                    null,
                                    null);
                        } else {
                            int errRes = res == CartRepository.ChangeResult.LIMIT_PRODUCTS
                                    ? R.string.cart_limit_products : R.string.cart_limit_quantity;
                            MmToast.showError(getActivity(), getString(errRes), null);
                        }
                    });
                } else {
                    onEntryClick(entry);
                }
            }
        });
        listRv.setAdapter(listAdapter);
    }

    private void handleToppingAdd(OrderMenuCatalog.OrderEntry entry) {
        if (entry == null || entry.product == null || !isAdded()) return;
        com.coffeeshop.client.catalog.model.Product toppingProduct = entry.product;
        com.coffeeshop.client.model.SelectedOptions none = new com.coffeeshop.client.model.SelectedOptions(
                null, null, null, java.util.Collections.emptyList(), false, "");
        CartRepository.ChangeResult res = CartRepository.add(requireContext(), toppingProduct, none, 1);
        if (res == CartRepository.ChangeResult.OK) {
            refreshCartBar();
            MmToast.show(getActivity(),
                    getString(R.string.mm_toast_added_to_cart),
                    getString(R.string.mm_toast_cart_sub_format,
                            toppingProduct.name, CartRepository.totalQuantity(requireContext())),
                    R.drawable.ic_nav_cup_line,
                    null,
                    null);
        } else {
            int errRes = res == CartRepository.ChangeResult.LIMIT_PRODUCTS
                    ? R.string.cart_limit_products : R.string.cart_limit_quantity;
            MmToast.showError(getActivity(), getString(errRes), null);
        }
    }

    private void setupCartBar(View root) {
        root.findViewById(R.id.orderCartSummaryArea).setOnClickListener(v ->
                CartSheet.show(getChildFragmentManager(), this::refreshCartBar));
        root.findViewById(R.id.orderTopCartBtn).setOnClickListener(v -> {
            if (CartRepository.getItems(requireContext()).isEmpty()) {
                MmToast.show(getActivity(), getString(R.string.cart_empty_title));
            } else {
                CartSheet.show(getChildFragmentManager(), this::refreshCartBar);
            }
        });
        root.findViewById(R.id.orderCheckoutBtn).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), CheckoutActivity.class)));
    }

    public void refreshCartBar() {
        if (!isAdded() || cartBar == null) return;
        List<CartItem> items = CartRepository.getItems(requireContext());
        int totalAllQty = 0;
        int selectedQty = 0;
        int selectedTotal = 0;
        for (CartItem item : items) {
            totalAllQty += item.quantity;
            if (CartRepository.isSelected(requireContext(), item)) {
                selectedQty += item.quantity;
                selectedTotal += item.getLineTotal();
            }
        }
        TextView topBadge = getView() != null ? getView().findViewById(R.id.orderTopCartBadge) : null;
        if (topBadge != null) {
            if (totalAllQty <= 0) {
                topBadge.setVisibility(View.GONE);
            } else {
                topBadge.setVisibility(View.VISIBLE);
                topBadge.setText(totalAllQty > 9 ? "9+" : String.valueOf(totalAllQty));
            }
        }
        if (totalAllQty <= 0) {
            cartBar.setVisibility(View.GONE);
        } else {
            cartBar.setVisibility(View.VISIBLE);
            cartBadge.setText(String.valueOf(selectedQty));
            cartTotal.setText(OrderMenuCatalog.formatPrice(selectedTotal));
        }
    }

    private void loadMenu() {
        if (!CatalogStore.isLoaded()) {
            categories = new ArrayList<>();
            allEntries = new ArrayList<>();
            if (chipAdapter != null) chipAdapter.submitCategories(categories);
            applyFilter("");
            return;
        }
        categories = new ArrayList<>(CatalogStore.getCategories());
        if (chipAdapter != null) chipAdapter.submitCategories(categories);
        allEntries = OrderMenuCatalog.buildGroupedEntries(requireContext(), CatalogStore.getProducts());

        String target = pendingCategoryKey != null ? resolveCategoryKey(pendingCategoryKey) : null;
        if (target == null && selectedCategoryKey != null) {
            target = resolveCategoryKey(selectedCategoryKey);
        }
        if (target == null && !categories.isEmpty()) {
            target = categories.get(0).key();
        }
        selectedCategoryKey = target;
        pendingCategoryKey = null;
        if (chipAdapter != null && selectedCategoryKey != null) {
            int chipPos = chipAdapter.setSelectedCategoryKey(selectedCategoryKey);
            if (chipRv != null) chipRv.scrollToPosition(chipPos);
        }
        applyFilter(searchInput != null ? searchInput.getText().toString() : "");
    }

    private void applyFilter(String query) {
        String norm = HomeImages.normalize(query);
        List<OrderMenuCatalog.OrderEntry> filtered = new ArrayList<>();
        if (norm.isEmpty()) {
            if (selectedCategoryKey != null) {
                for (OrderMenuCatalog.OrderEntry e : allEntries) {
                    if (selectedCategoryKey.equalsIgnoreCase(e.categoryKey)) {
                        filtered.add(e);
                    }
                }
            } else {
                filtered.addAll(allEntries);
            }
        } else {
            for (OrderMenuCatalog.OrderEntry e : allEntries) {
                if (HomeImages.normalize(e.name).contains(norm)
                        || HomeImages.normalize(e.englishName).contains(norm)
                        || HomeImages.normalize(e.ingredients).contains(norm)) {
                    filtered.add(e);
                }
            }
        }
        listAdapter.submitEntries(filtered);
        if (emptyStateView != null) {
            if (filtered.isEmpty()) {
                listRv.setVisibility(View.GONE);
                emptyStateView.setVisibility(View.VISIBLE);
                if (!CatalogStore.isLoaded()) {
                    emptyStateView.setText("Đang tải thực đơn...");
                } else if (!norm.isEmpty()) {
                    emptyStateView.setText("Không tìm thấy món phù hợp");
                } else {
                    emptyStateView.setText("Chưa có sản phẩm trong danh mục này");
                }
            } else {
                listRv.setVisibility(View.VISIBLE);
                emptyStateView.setVisibility(View.GONE);
            }
        }
    }
}
