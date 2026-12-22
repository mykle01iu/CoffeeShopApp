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
import com.coffeeshop.client.catalog.data.CatalogStore;
import com.coffeeshop.client.ui.common.FontUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Adapter cho hàng chip danh mục động lấy từ Backend trên màn Đặt hàng. */
public class OrderChipAdapter extends RecyclerView.Adapter<OrderChipAdapter.Holder> {
    public interface Listener {
        void onChipClick(CatalogStore.CategoryItem category, int position);
    }

    private final List<CatalogStore.CategoryItem> categories = new ArrayList<>();
    private final Listener listener;
    private int selectedIndex = 0;

    public OrderChipAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitCategories(List<CatalogStore.CategoryItem> list) {
        categories.clear();
        if (list != null) categories.addAll(list);
        if (selectedIndex >= categories.size()) selectedIndex = 0;
        notifyDataSetChanged();
    }

    public int setSelectedCategoryKey(String key) {
        if (key == null || categories.isEmpty()) return selectedIndex;
        String clean = key.trim().toLowerCase(Locale.ROOT);
        for (int i = 0; i < categories.size(); i++) {
            CatalogStore.CategoryItem item = categories.get(i);
            if (item.key().equals(clean) || item.name.trim().toLowerCase(Locale.ROOT).equals(clean)) {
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
        CatalogStore.CategoryItem cat = categories.get(position);
        Context ctx = holder.itemView.getContext();
        boolean active = position == selectedIndex;
        holder.text.setText(cat.name);
        holder.text.setTypeface(FontUtils.beVietnamPro(ctx, active ? 700 : 600));
        holder.text.setBackgroundResource(active ? R.drawable.bg_red_grad_round : R.drawable.bg_mm_order_chip);
        holder.text.setTextColor(ContextCompat.getColor(ctx, active ? R.color.mm_order_card : R.color.mm_order_text));
        holder.text.setElevation(active ? 6f : 0f);
        holder.text.setOnClickListener(v -> {
            setSelectedCategoryKey(cat.key());
            if (listener != null) listener.onChipClick(cat, position);
        });
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView text;

        Holder(@NonNull View itemView) {
            super(itemView);
            text = (TextView) itemView;
        }
    }
}
