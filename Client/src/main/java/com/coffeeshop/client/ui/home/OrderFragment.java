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
    private LinearLayoutManager listLm;
    private OrderChipAdapter chipAdapter;
    private OrderListAdapter listAdapter;

    private View cartBar;
    private TextView cartBadge;
    private TextView cartTotal;

    private List<OrderMenuCatalog.OrderEntry> allEntries = new ArrayList<>();
    private MenuCategory pendingCategory;
    private boolean userScrolling = false;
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
        pendingCategory = category;
        if (listAdapter == null || listRv == null || category == null) return;
        int pos = listAdapter.getHeaderPosition(category);
        if (pos >= 0) {
            listRv.post(() -> {
                listLm.scrollToPositionWithOffset(pos, 0);
                int chipPos = chipAdapter.setSelectedCategory(category);
                chipRv.smoothScrollToPosition(chipPos);
                pendingCategory = null;
            });
        }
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
        chipAdapter = new OrderChipAdapter((cat, pos) -> {
            userScrolling = false;
            scrollToCategory(cat);
        });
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
        listRv.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                if (newState == RecyclerView.SCROLL_STATE_DRAGGING) userScrolling = true;
            }

            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (!userScrolling) return;
                int first = listLm.findFirstVisibleItemPosition();
                MenuCategory cat = listAdapter.getCategoryAt(first);
                if (cat != null) {
                    int chipPos = chipAdapter.setSelectedCategory(cat);
                    chipRv.smoothScrollToPosition(chipPos);
                }
            }
        });
    }

    private void handleToppingAdd(OrderMenuCatalog.OrderEntry entry) {
        if (entry == null || !isAdded()) return;
        List<com.coffeeshop.client.model.CartItem> cart = CartRepository.getItems(requireContext());
        if (cart.isEmpty()) {
            MmToast.show(getActivity(), getString(R.string.order_topping_pick_drink));
            return;
        }
        if (cart.size() == 1) {
            applyToppingToCartItem(entry, cart.get(0));
            return;
        }
        String[] labels = new String[cart.size()];
        for (int i = 0; i < cart.size(); i++) {
            com.coffeeshop.client.model.CartItem item = cart.get(i);
            String opt = item.options != null ? item.options.summary() : "";
            labels[i] = opt.isEmpty() ? item.product.name : (item.product.name + " (" + opt + ")");
        }
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle("Thêm \"" + entry.name + "\" vào ly nào?")
                .setItems(labels, (dialog, which) -> applyToppingToCartItem(entry, cart.get(which)))
                .show();
    }

    private void applyToppingToCartItem(OrderMenuCatalog.OrderEntry entry,
                                        com.coffeeshop.client.model.CartItem target) {
        if (target == null || !isAdded()) return;
        com.coffeeshop.client.model.SelectedOptions cur = target.options;
        List<com.coffeeshop.client.model.Topping> nextToppings = new ArrayList<>(cur.toppings);
        for (com.coffeeshop.client.model.Topping existing : nextToppings) {
            if (existing.name != null && existing.name.equalsIgnoreCase(entry.name)) {
                MmToast.show(getActivity(), entry.name + " đã có trong " + target.product.name);
                return;
            }
        }
        com.coffeeshop.client.model.Topping matched = null;
        for (com.coffeeshop.client.model.ToppingOption opt : com.coffeeshop.client.data.OptionsConfig
                .forProduct(target.product).toppings) {
            String optName = getString(opt.nameRes);
            if (optName.equalsIgnoreCase(entry.name)) {
                matched = new com.coffeeshop.client.model.Topping(opt.id, optName, opt.price);
                break;
            }
        }
        if (matched == null) {
            String topId = "top_" + Math.abs(entry.name.hashCode());
            matched = new com.coffeeshop.client.model.Topping(topId, entry.name, entry.priceM);
        }
        nextToppings.add(matched);
        com.coffeeshop.client.model.SelectedOptions updated = new com.coffeeshop.client.model.SelectedOptions(
                cur.size, cur.sugar, cur.ice, nextToppings, cur.warmUp, cur.note);
        CartRepository.ChangeResult res = CartRepository.update(requireContext(), target, updated, target.quantity);
        if (res == CartRepository.ChangeResult.OK) {
            refreshCartBar();
            MmToast.show(getActivity(),
                    "Đã thêm " + entry.name,
                    "Vào " + target.product.name,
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
        List<Product> source = CatalogStore.isLoaded() ? CatalogStore.getProducts() : ProductRepository.getFallbackProducts();
        allEntries = OrderMenuCatalog.buildGroupedEntries(requireContext(), source);
        applyFilter(searchInput != null ? searchInput.getText().toString() : "");
        if (pendingCategory != null) scrollToCategory(pendingCategory);
    }

    private void applyFilter(String query) {
        String norm = HomeImages.normalize(query);
        if (norm.isEmpty()) {
            listAdapter.submitEntries(allEntries);
            return;
        }
        List<OrderMenuCatalog.OrderEntry> filtered = new ArrayList<>();
        for (OrderMenuCatalog.OrderEntry e : allEntries) {
            if (HomeImages.normalize(e.name).contains(norm)
                    || HomeImages.normalize(e.englishName).contains(norm)
                    || HomeImages.normalize(e.ingredients).contains(norm)) {
                filtered.add(e);
            }
        }
        listAdapter.submitEntries(filtered);
    }
}
