package com.coffeeshop.client.ui.home.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.coffeeshop.client.R;
import com.coffeeshop.client.data.CartRepository;
import com.coffeeshop.client.model.CartItem;
import com.coffeeshop.client.model.SelectedOptions;
import com.coffeeshop.client.model.Topping;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.home.HomeImages;
import com.coffeeshop.client.ui.home.OrderMenuCatalog;

import java.util.ArrayList;
import java.util.List;

/** Adapter cho từng dòng món trong CartSheet. */
public class CartSheetAdapter extends RecyclerView.Adapter<CartSheetAdapter.Holder> {
    public interface Listener {
        void onEdit(CartItem item);
        void onMinus(CartItem item);
        void onPlus(CartItem item);
        void onToggleSelect(CartItem item, boolean selected);
    }

    private final List<CartItem> items = new ArrayList<>();
    private final Listener listener;

    public CartSheetAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<CartItem> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_cart_sheet_line, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        CartItem item = items.get(position);
        Context ctx = h.itemView.getContext();
        HomeImages.bindDrinkImage(h.img, item.product);
        h.title.setText(item.product.name);
        h.title.setTypeface(FontUtils.beVietnamPro(ctx, 700));

        String opts = buildOptionsBullets(item.options);
        h.options.setText(opts);
        h.options.setVisibility(opts.isEmpty() ? View.GONE : View.VISIBLE);

        h.price.setText(OrderMenuCatalog.formatPrice(item.getLineTotal()));
        h.price.setTypeface(FontUtils.beVietnamPro(ctx, 700));
        h.qty.setText(String.valueOf(item.quantity));
        h.qty.setTypeface(FontUtils.beVietnamPro(ctx, 700));

        h.divider.setVisibility(position < items.size() - 1 ? View.VISIBLE : View.GONE);

        boolean selected = CartRepository.isSelected(ctx, item);
        h.checkBox.setOnCheckedChangeListener(null);
        h.checkBox.setChecked(selected);
        h.itemView.setAlpha(selected ? 1.0f : 0.6f);
        h.checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (listener != null) listener.onToggleSelect(item, isChecked);
        });

        h.editBtn.setOnClickListener(v -> { if (listener != null) listener.onEdit(item); });
        h.minusBtn.setOnClickListener(v -> { if (listener != null) listener.onMinus(item); });
        h.plusBtn.setOnClickListener(v -> { if (listener != null) listener.onPlus(item); });
    }

    private String buildOptionsBullets(SelectedOptions o) {
        if (o == null) return "";
        List<String> lines = new ArrayList<>();
        if (o.size != null) lines.add("• Size " + o.size.label);
        if (o.sugar != null) lines.add("• " + o.sugar.label);
        if (o.ice != null) lines.add("• " + o.ice.label);
        if (o.toppings != null) {
            for (Topping t : o.toppings) {
                lines.add("• 1× " + t.name);
            }
        }
        if (o.note != null && !o.note.trim().isEmpty()) {
            lines.add("• Ghi chú: " + o.note.trim());
        }
        return android.text.TextUtils.join("\n", lines);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final CheckBox checkBox;
        final ImageView img;
        final TextView title, options, price, minusBtn, qty, plusBtn;
        final ImageButton editBtn;
        final View divider;

        Holder(@NonNull View v) {
            super(v);
            checkBox = v.findViewById(R.id.cartLineCheckBox);
            img = v.findViewById(R.id.cartLineImg);
            title = v.findViewById(R.id.cartLineTitle);
            options = v.findViewById(R.id.cartLineOptions);
            price = v.findViewById(R.id.cartLinePrice);
            minusBtn = v.findViewById(R.id.cartLineMinusBtn);
            qty = v.findViewById(R.id.cartLineQty);
            plusBtn = v.findViewById(R.id.cartLinePlusBtn);
            editBtn = v.findViewById(R.id.cartLineEditBtn);
            divider = v.findViewById(R.id.cartLineDivider);
        }
    }
}
