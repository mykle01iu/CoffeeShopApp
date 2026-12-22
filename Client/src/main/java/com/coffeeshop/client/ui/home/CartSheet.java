package com.coffeeshop.client.ui.home;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.CartRepository;
import com.coffeeshop.client.model.CartItem;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.MmToast;
import com.coffeeshop.client.ui.common.Snack;
import com.coffeeshop.client.ui.home.adapter.CartSheetAdapter;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

/** BottomSheetDialogFragment Giỏ hàng S4 Đỏ hồng mận. */
public class CartSheet extends BottomSheetDialogFragment {
    public interface Listener {
        void onCartChanged();
    }

    private Listener listener;
    private CartSheetAdapter adapter;
    private TextView subtotalLabel;
    private TextView subtotalValue;
    private TextView badge;
    private TextView totalText;
    private View checkoutBtn;

    public static void show(FragmentManager fm, Listener listener) {
        if (fm.findFragmentByTag("cart_sheet") != null) return;
        CartSheet sheet = new CartSheet();
        sheet.listener = listener;
        sheet.show(fm, "cart_sheet");
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        BottomSheetDialog dialog = (BottomSheetDialog) super.onCreateDialog(savedInstanceState);
        dialog.setOnShowListener(d -> {
            FrameLayout bottomSheet = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet != null) {
                bottomSheet.setBackgroundColor(Color.TRANSPARENT);
                BottomSheetBehavior<FrameLayout> behavior = BottomSheetBehavior.from(bottomSheet);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                behavior.setSkipCollapsed(true);
                int maxH = Math.round(getResources().getDisplayMetrics().heightPixels * 0.85f);
                ViewGroup.LayoutParams lp = bottomSheet.getLayoutParams();
                lp.height = maxH;
                bottomSheet.setLayoutParams(lp);
            }
            Window w = dialog.getWindow();
            if (w != null) {
                w.setDimAmount(0.45f);
                w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            }
        });
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_cart, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        FontUtils.applyInter(view);
        ((TextView) view.findViewById(R.id.cartSheetTitle)).setTypeface(FontUtils.beVietnamPro(requireContext(), 700));

        subtotalLabel = view.findViewById(R.id.cartSheetSubtotalLabel);
        subtotalValue = view.findViewById(R.id.cartSheetSubtotalValue);
        badge = view.findViewById(R.id.cartSheetBadge);
        totalText = view.findViewById(R.id.cartSheetTotal);

        RecyclerView rv = view.findViewById(R.id.cartSheetRecyclerView);
        rv.setLayoutManager(new LinearLayoutManager(requireContext(), RecyclerView.VERTICAL, false));
        adapter = new CartSheetAdapter(new CartSheetAdapter.Listener() {
            @Override
            public void onEdit(CartItem item) {
                ProductOptionsSheet.show(requireActivity(), item.product, item, (next, qty) -> {
                    CartRepository.ChangeResult res = CartRepository.update(requireContext(), item, next, qty);
                    if (res != CartRepository.ChangeResult.OK) {
                        Snack.show(requireView(), R.string.cart_limit_quantity, Snackbar.LENGTH_SHORT).show();
                        return;
                    }
                    refresh();
                });
            }

            @Override
            public void onMinus(CartItem item) {
                if (item.quantity <= 1) {
                    int imgRes = HomeImages.resolveDrinkDrawable(requireContext(), item.product);
                    String opts = item.getOptionSummary(requireContext());
                    RemoveItemDialog.newInstance(item.product.name, opts, imgRes, () -> {
                        if (!isAdded()) return;
                        Activity host = getActivity();
                        CartRepository.update(requireContext(), item, item.options, 0);
                        refresh();
                        if (host != null) {
                            MmToast.show(host, host.getString(R.string.remove_item_done, item.product.name));
                        }
                    }).show(getParentFragmentManager(), "RemoveItemDialog");
                } else {
                    CartRepository.update(requireContext(), item, item.options, item.quantity - 1);
                    refresh();
                }
            }

            @Override
            public void onPlus(CartItem item) {
                CartRepository.ChangeResult res = CartRepository.update(requireContext(), item, item.options, item.quantity + 1);
                if (res != CartRepository.ChangeResult.OK) {
                    Snack.show(requireView(), R.string.cart_limit_quantity, Snackbar.LENGTH_SHORT).show();
                    return;
                }
                refresh();
            }

            @Override
            public void onToggleSelect(CartItem item, boolean selected) {
                CartRepository.setSelected(requireContext(), item, selected);
                refresh();
            }
        });
        rv.setAdapter(adapter);

        view.findViewById(R.id.cartSheetCloseBtn).setOnClickListener(v -> dismissAllowingStateLoss());
        view.findViewById(R.id.cartSheetAddMoreBtn).setOnClickListener(v -> dismissAllowingStateLoss());
        checkoutBtn = view.findViewById(R.id.cartSheetCheckoutBtn);
        checkoutBtn.setOnClickListener(v -> {
            if (CartRepository.getSelectedItems(requireContext()).isEmpty()) {
                Snack.show(requireView(), R.string.checkout_no_selected_items, Snackbar.LENGTH_SHORT).show();
                return;
            }
            dismissAllowingStateLoss();
            startActivity(new Intent(requireContext(), CheckoutActivity.class));
        });

        refresh();
    }

    private void refresh() {
        if (!isAdded()) return;
        List<CartItem> items = CartRepository.getItems(requireContext());
        if (items.isEmpty()) {
            if (listener != null) listener.onCartChanged();
            dismissAllowingStateLoss();
            return;
        }
        adapter.submitList(items);
        int qty = 0;
        int total = 0;
        for (CartItem item : items) {
            if (CartRepository.isSelected(requireContext(), item)) {
                qty += item.quantity;
                total += item.getLineTotal();
            }
        }
        subtotalLabel.setText(getString(R.string.cart_sheet_subtotal, qty));
        String money = OrderMenuCatalog.formatPrice(total);
        subtotalValue.setText(money);
        badge.setText(String.valueOf(qty));
        totalText.setText(money);
        if (checkoutBtn != null) {
            boolean hasSelected = qty > 0;
            checkoutBtn.setEnabled(hasSelected);
            checkoutBtn.setAlpha(hasSelected ? 1.0f : 0.45f);
        }
        if (listener != null) listener.onCartChanged();
    }
}
