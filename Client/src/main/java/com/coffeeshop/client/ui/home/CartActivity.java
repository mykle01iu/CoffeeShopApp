package com.coffeeshop.client.ui.home;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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
import java.util.List;

/** Màn hình giỏ hàng cục bộ. */
public class CartActivity extends Activity {
    private RecyclerView recyclerView;
    private View emptyView;
    private View bottomBar;
    private TextView subtotalText;
    private TextView emptyMessage;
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
        findViewById(R.id.btnBrowseMenu).setOnClickListener(view -> {
            startActivity(new Intent(this, MenuActivity.class));
            finish();
        });
        findViewById(R.id.btnCheckout).setOnClickListener(view -> startActivity(new Intent(this, CheckoutActivity.class)));
        adapter = new CartAdapter(new CartAdapter.OnCartActionListener() {
            @Override public void onIncrease(CartItem item) {
                CartRepository.ChangeResult result = CartRepository.increase(CartActivity.this, item);
                if (result != CartRepository.ChangeResult.OK) showLimit(result);
                loadCart();
            }

            @Override public void onDecrease(CartItem item) {
                if (item.quantity <= 1) removeWithUndo(item);
                else {
                    CartRepository.decrease(CartActivity.this, item);
                    loadCart();
                }
            }

            @Override public void onRemove(CartItem item) { removeWithUndo(item); }

            @Override public void onEdit(CartItem item, View anchor) {
                ProductOptionsSheet.show(CartActivity.this, item.product, item, (options, quantity) -> {
                    CartRepository.ChangeResult result = CartRepository.update(CartActivity.this, item, options, quantity);
                    if (result != CartRepository.ChangeResult.OK) {
                        showLimit(result);
                        return;
                    }
                    loadCart();
                    Snackbar.make(findViewById(android.R.id.content), getString(R.string.options_updated_snackbar, item.product.name, CartRepository.totalQuantity(CartActivity.this)), Snackbar.LENGTH_SHORT).show();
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
            adapter.submit(Collections.emptyList());
            recyclerView.setVisibility(View.GONE);
            bottomBar.setVisibility(View.GONE);
            emptyMessage.setText(R.string.cart_menu_unavailable);
            emptyView.setVisibility(View.VISIBLE);
            return;
        }

        int removed = CartRepository.pruneUnavailable(this);
        if (removed > 0) Snackbar.make(findViewById(android.R.id.content), R.string.cart_unavailable_removed, Snackbar.LENGTH_LONG).show();
        List<CartItem> items = CartRepository.getItems(this);
        adapter.submit(items);
        boolean empty = items.isEmpty();
        recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
        bottomBar.setVisibility(empty ? View.GONE : View.VISIBLE);
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        emptyMessage.setText(R.string.cart_empty_title);
        if (!empty) subtotalText.setText(MoneyFormat.format(CartRepository.subtotal(this)));
    }

    private void showLimit(CartRepository.ChangeResult result) {
        int message = result == CartRepository.ChangeResult.LIMIT_PRODUCTS ? R.string.cart_limit_products : R.string.cart_limit_quantity;
        Snackbar.make(findViewById(android.R.id.content), message, Snackbar.LENGTH_LONG).show();
    }

    private void removeWithUndo(CartItem item) {
        CartRepository.remove(this, item);
        loadCart();
        Snackbar.make(findViewById(android.R.id.content), getString(R.string.cart_removed_snackbar, item.product.name), Snackbar.LENGTH_LONG)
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
        }

        private final List<CartItem> items = new ArrayList<>();
        private final OnCartActionListener listener;

        public CartAdapter(OnCartActionListener listener) { this.listener = listener; }

        public void submit(List<CartItem> cartItems) {
            List<CartItem> next = cartItems == null ? new ArrayList<>() : new ArrayList<>(cartItems);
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
                            == totalQuantityForProduct(next, newItem.product.id);
                }
            });
            items.clear();
            items.addAll(next);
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
            holder.price.setText(MoneyFormat.format(item.getLineTotal()));
            holder.qty.setText(String.valueOf(item.quantity));
            holder.image.setImageResource(item.product.imageRes);
            String summary = item.getOptionSummary(holder.itemView.getContext());
            holder.options.setText(summary);
            holder.options.setVisibility(summary.isEmpty() ? View.GONE : View.VISIBLE);
            holder.note.setText(holder.itemView.getContext().getString(R.string.cart_note_format, item.options.note));
            holder.note.setVisibility(item.options.note.isEmpty() ? View.GONE : View.VISIBLE);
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
            }
        }
    }
}
