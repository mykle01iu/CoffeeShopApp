package com.coffeeshop.client.ui.home.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.coffeeshop.client.R;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.home.MenuCategory;

/** Adapter cho hàng 8 chip danh mục trên màn Đặt hàng. */
public class OrderChipAdapter extends RecyclerView.Adapter<OrderChipAdapter.Holder> {
    public interface Listener {
        void onChipClick(MenuCategory category, int position);
    }

    private final MenuCategory[] categories = MenuCategory.values();
    private final Listener listener;
    private int selectedIndex = 0;

    public OrderChipAdapter(Listener listener) {
        this.listener = listener;
    }

    public int setSelectedCategory(MenuCategory cat) {
        if (cat == null) return selectedIndex;
        for (int i = 0; i < categories.length; i++) {
            if (categories[i] == cat) {
                if (selectedIndex != i) {
                    int prev = selectedIndex;
                    selectedIndex = i;
                    notifyItemChanged(prev);
                    notifyItemChanged(i);
                }
                return i;
            }
        }
        return selectedIndex;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_order_chip, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        MenuCategory cat = categories[position];
        Context ctx = holder.itemView.getContext();
        boolean active = position == selectedIndex;
        holder.text.setText(cat.displayName);
        holder.text.setTypeface(FontUtils.beVietnamPro(ctx, active ? 700 : 600));
        holder.text.setBackgroundResource(active ? R.drawable.bg_red_grad_round : R.drawable.bg_mm_order_chip);
        holder.text.setTextColor(ContextCompat.getColor(ctx, active ? R.color.mm_order_card : R.color.mm_order_text));
        holder.text.setElevation(active ? 6f : 0f);
        holder.text.setOnClickListener(v -> {
            setSelectedCategory(cat);
            if (listener != null) listener.onChipClick(cat, position);
        });
    }

    @Override
    public int getItemCount() {
        return categories.length;
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView text;

        Holder(@NonNull View itemView) {
            super(itemView);
            text = (TextView) itemView;
        }
    }
}
