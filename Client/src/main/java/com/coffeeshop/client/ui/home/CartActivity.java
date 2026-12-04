package com.coffeeshop.client.ui.home;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.coffeeshop.client.R;
import com.coffeeshop.client.catalog.data.CatalogStore;
import com.coffeeshop.client.data.CartRepository;
import com.coffeeshop.client.model.CartItem;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.common.MoneyFormat;
import com.coffeeshop.client.ui.common.SystemInsets;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Màn hình giỏ hàng cục bộ. */
public class CartActivity extends Activity {
    private RecyclerView recyclerView;
    private View emptyView;
    private View bottomBar;
    private TextView subtotalText;
    private TextView emptyMessage;
    private TextView subtotalLabel;
    private TextView checkoutButton;
    private CheckBox selectAll;
    private CartAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cart);
        SystemInsets.apply(this);
        FontUtils.applyInter(findViewById(android.R.id.content));
        ((TextView) findViewById(R.id.cartTitle)).setTypeface(FontUtils.lora(this, 600));
        findViewById(R.id.cartBack).setOnClickListener(view -> finish());
        recyclerView = findViewById(R.id.cartRecyclerView);
        emptyView = findViewById(R.id.cartEmptyView);
        emptyMessage = findViewById(R.id.cartEmptyMessage);
        bottomBar = findViewById(R.id.cartBottomBar);
        subtotalText = findViewById(R.id.cartSubtotalText);
        subtotalLabel = findViewById(R.id.cartSubtotalLabel);
        checkoutButton = findViewById(R.id.btnCheckout);
        selectAll = findViewById(R.id.cartSelectAll);
        // Bấm "Tất cả": nếu đang chọn hết thì bỏ chọn hết, ngược lại chọn hết.
        selectAll.setOnClickListener(view -> {
            boolean allSelected = CartRepository.getSelectedItems(this).size() == CartRepository.getItems(this).size();
            CartRepository.setAllSelected(this, !allSelected);
            loadCart();
        });
        findViewById(R.id.btnBrowseMenu).setOnClickListener(view -> {
            startActivity(new Intent(this, MenuActivity.class));
            finish();
        });
        checkoutButton.setOnClickListener(view -> {
            if (CartRepository.getSelectedItems(this).isEmpty()) {
                com.coffeeshop.client.ui.common.Snack.show(findViewById(android.R.id.content), R.string.cart_none_selected, Snackbar.LENGTH_SHORT).show();
                return;
            }
            startActivity(new Intent(this, CheckoutActivity.class));
        });
        adapter = new CartAdapter(new CartAdapter.OnCartActionListener() {
            @Override public void onIncrease(CartItem item) {
                CartRepository.ChangeResult result = CartRepository.increase(CartActivity.this, item);
                if (result != CartRepository.ChangeResult.OK) showLimit(result);
                loadCart();
            }

            @Override public void onDecrease(CartItem item) {
                if (item.quantity <= 1) confirmRemove(item);
                else {
                    CartRepository.decrease(CartActivity.this, item);
                    loadCart();
                }
            }

            @Override public void onRemove(CartItem item) { removeWithUndo(item); }

            @Override public void onToggle(CartItem item, boolean selected) {
                CartRepository.setSelected(CartActivity.this, item, selected);
                loadCart();
            }

            @Override public void onEdit(CartItem item, View anchor) {
                ProductOptionsSheet.show(CartActivity.this, item.product, item, (options, quantity) -> {
                    CartRepository.ChangeResult result = CartRepository.update(CartActivity.this, item, options, quantity);
                    if (result != CartRepository.ChangeResult.OK) {
                        showLimit(result);
                        return;
                    }
                    loadCart();
                    com.coffeeshop.client.ui.common.Snack.show(findViewById(android.R.id.content), getString(R.string.options_updated_snackbar, item.product.name, CartRepository.totalQuantity(CartActivity.this)), Snackbar.LENGTH_SHORT).show();
                });
            }
        });
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    @Override protected void onResume() {
        super.onResume();
        loadCart();
    }

    private void loadCart() {
        if (!CatalogStore.isLoaded()) {
            adapter.submit(Collections.emptyList(), Collections.emptySet());
            selectAll.setVisibility(View.GONE);
            recyclerView.setVisibility(View.GONE);
            bottomBar.setVisibility(View.GONE);
            emptyMessage.setText(R.string.cart_menu_unavailable);
            emptyView.setVisibility(View.VISIBLE);
            return;
        }

        int removed = CartRepository.pruneUnavailable(this);
        if (removed > 0) com.coffeeshop.client.ui.common.Snack.show(findViewById(android.R.id.content), R.string.cart_unavailable_removed, Snackbar.LENGTH_LONG).show();
        List<CartItem> items = CartRepository.getItems(this);
        Set<String> selectedKeys = new HashSet<>();
        for (CartItem item : CartRepository.getSelectedItems(this)) selectedKeys.add(item.getLineKey());
        adapter.submit(items, selectedKeys);
        boolean empty = items.isEmpty();
        recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
        bottomBar.setVisibility(empty ? View.GONE : View.VISIBLE);
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        emptyMessage.setText(R.string.cart_empty_title);
        selectAll.setVisibility(empty ? View.GONE : View.VISIBLE);
        selectAll.setChecked(!empty && selectedKeys.size() == items.size());
        if (!empty) {
            int selectedQuantity = CartRepository.selectedQuantity(this);
            subtotalText.setText(MoneyFormat.format(this, CartRepository.selectedSubtotal(this)));
            subtotalLabel.setText(getString(R.string.cart_subtotal_selected, selectedQuantity));
            checkoutButton.setText(getString(R.string.cart_checkout_count, selectedQuantity));
            boolean canCheckout = !selectedKeys.isEmpty();
            checkoutButton.setEnabled(canCheckout);
            checkoutButton.setAlpha(canCheckout ? 1f : 0.5f);
        }
    }

    private void showLimit(CartRepository.ChangeResult result) {
        int message = result == CartRepository.ChangeResult.LIMIT_PRODUCTS ? R.string.cart_limit_products : R.string.cart_limit_quantity;
        com.coffeeshop.client.ui.common.Snack.show(findViewById(android.R.id.content), message, Snackbar.LENGTH_LONG).show();
    }

    /** Hỏi lại trước khi xoá món khi bấm "−" lúc số lượng chỉ còn 1. */
    private void confirmRemove(CartItem item) {
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle(R.string.cart_confirm_remove_title)
                .setMessage(getString(R.string.cart_confirm_remove_message, item.product.name))
                .setPositiveButton(R.string.cart_confirm_remove_yes, (dialog, which) -> removeWithUndo(item))
                .setNegativeButton(R.string.cart_confirm_remove_no, (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void removeWithUndo(CartItem item) {
        CartRepository.remove(this, item);
        loadCart();
        com.coffeeshop.client.ui.common.Snack.show(findViewById(android.R.id.content), getString(R.string.cart_removed_snackbar, item.product.name), Snackbar.LENGTH_LONG)
                .setAction(R.string.cart_undo, view -> {
                    CartRepository.ChangeResult result = CartRepository.add(this, item.product, item.options, item.quantity);
                    if (result != CartRepository.ChangeResult.OK) showLimit(result);
                    loadCart();
                }).show();
    }

    public static class CartAdapter extends RecyclerView.Adapter<CartAdapter.Holder> {
        public interface OnCartActionListener {
            void onIncrease(CartItem item);
            void onDecrease(CartItem item);
            void onRemove(CartItem item);
            void onEdit(CartItem item, View anchor);
            void onToggle(CartItem item, boolean selected);
        }

        private final List<CartItem> items = new ArrayList<>();
        private final Set<String> selectedKeys = new HashSet<>();
        private final OnCartActionListener listener;

        public CartAdapter(OnCartActionListener listener) { this.listener = listener; }

        public void submit(List<CartItem> cartItems, Set<String> selected) {
            List<CartItem> next = cartItems == null ? new ArrayList<>() : new ArrayList<>(cartItems);
            Set<String> nextSelected = selected == null ? new HashSet<>() : new HashSet<>(selected);
            DiffUtil.DiffResult diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
                @Override public int getOldListSize() { return items.size(); }
                @Override public int getNewListSize() { return next.size(); }
                @Override public boolean areItemsTheSame(int oldPosition, int newPosition) { return items.get(oldPosition).getLineKey().equals(next.get(newPosition).getLineKey()); }
                @Override public boolean areContentsTheSame(int oldPosition, int newPosition) {
                    CartItem oldItem = items.get(oldPosition);
                    CartItem newItem = next.get(newPosition);
                    return oldItem.quantity == newItem.quantity
                            && oldItem.getLineTotal() == newItem.getLineTotal()
                            && oldItem.options.note.equals(newItem.options.note)
                            && totalQuantityForProduct(items, oldItem.product.id)
                            == totalQuantityForProduct(next, newItem.product.id)
                            && selectedKeys.contains(oldItem.getLineKey())
                            == nextSelected.contains(newItem.getLineKey());
                }
            });
            items.clear();
            items.addAll(next);
            selectedKeys.clear();
            selectedKeys.addAll(nextSelected);
            diff.dispatchUpdatesTo(this);
        }

        private static int totalQuantityForProduct(List<CartItem> cartItems, int productId) {
            int total = 0;
            for (CartItem cartItem : cartItems) {
                if (cartItem.product.id == productId) total += cartItem.quantity;
            }
            return total;
        }

        @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_cart_line, parent, false);
            return new Holder(view);
        }

        @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
            CartItem item = items.get(position);
            holder.name.setText(item.product.name);
            holder.price.setText(MoneyFormat.format(holder.itemView.getContext(), item.getLineTotal()));
            holder.qty.setText(String.valueOf(item.quantity));
            com.coffeeshop.client.ui.common.ImageLoader.load(holder.image, item.product);
            String summary = item.getOptionSummary(holder.itemView.getContext());
            holder.options.setText(summary);
            holder.options.setVisibility(summary.isEmpty() ? View.GONE : View.VISIBLE);
            holder.note.setText(holder.itemView.getContext().getString(R.string.cart_note_format, item.options.note));
            holder.note.setVisibility(item.options.note.isEmpty() ? View.GONE : View.VISIBLE);
            boolean selected = selectedKeys.contains(item.getLineKey());
            holder.check.setOnCheckedChangeListener(null);
            holder.check.setChecked(selected);
            holder.check.setOnCheckedChangeListener((button, checked) -> { if (listener != null) listener.onToggle(item, checked); });
            // Món bỏ chọn vẫn hiển thị rõ như bình thường, chỉ khác ở ô tích.
            holder.image.setAlpha(1f);
            holder.content.setAlpha(1f);
            holder.btnPlus.setOnClickListener(view -> { if (listener != null) listener.onIncrease(item); });
            int productQuantity = 0;
            for (CartItem cartItem : items) if (cartItem.product.id == item.product.id) productQuantity += cartItem.quantity;
            boolean canIncrease = productQuantity < CartRepository.MAX_QTY_PER_PRODUCT;
            holder.btnPlus.setEnabled(canIncrease);
            holder.btnPlus.setAlpha(canIncrease ? 1f : 0.45f);
            holder.btnMinus.setOnClickListener(view -> { if (listener != null) listener.onDecrease(item); });
            holder.btnRemove.setOnClickListener(view -> { if (listener != null) listener.onRemove(item); });
            holder.itemView.setOnClickListener(view -> { if (listener != null) listener.onEdit(item, view); });
        }

        @Override public int getItemCount() { return items.size(); }

        static class Holder extends RecyclerView.ViewHolder {
            final TextView name;
            final TextView price;
            final TextView qty;
            final TextView btnMinus;
            final TextView btnPlus;
            final TextView options;
            final TextView note;
            final ImageView image;
            final ImageButton btnRemove;
            final CheckBox check;
            final View content;

            Holder(View view) {
                super(view);
                name = view.findViewById(R.id.cartItemName);
                price = view.findViewById(R.id.cartItemPrice);
                options = view.findViewById(R.id.cartItemOptions);
                note = view.findViewById(R.id.cartItemNote);
                qty = view.findViewById(R.id.cartItemQty);
                btnMinus = view.findViewById(R.id.btnCartMinus);
                btnPlus = view.findViewById(R.id.btnCartPlus);
                image = view.findViewById(R.id.cartItemImage);
                btnRemove = view.findViewById(R.id.btnRemoveCartItem);
                check = view.findViewById(R.id.cartItemCheck);
                content = view.findViewById(R.id.cartItemContent);
            }
        }
    }
}
