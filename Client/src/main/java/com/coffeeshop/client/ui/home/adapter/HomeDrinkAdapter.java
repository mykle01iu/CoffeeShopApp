package com.coffeeshop.client.ui.home.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.coffeeshop.client.R;
import com.coffeeshop.client.catalog.model.Product;
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.home.HomeImages;
import com.coffeeshop.client.ui.home.HomeSections;

import java.util.ArrayList;
import java.util.List;

/** Adapter cho hàng ngang "Món bán chạy" và "Dành cho bạn" trên Trang chủ. */
public class HomeDrinkAdapter extends RecyclerView.Adapter<HomeDrinkAdapter.ViewHolder> {
    public interface Listener {
        void onDrinkClick(Product product);
        void onAddClick(Product product);
    }

    private final List<Product> items = new ArrayList<>();
    private final boolean showBestSellerBadge;
    private final Listener listener;

    public HomeDrinkAdapter(boolean showBestSellerBadge, Listener listener) {
        this.showBestSellerBadge = showBestSellerBadge;
        this.listener = listener;
    }

    public void submitList(List<Product> products) {
        items.clear();
        if (products != null) items.addAll(products);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_home_drink, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Product product = items.get(position);
        Context context = holder.itemView.getContext();
        holder.image.setImageResource(HomeImages.resolveDrinkDrawable(context, product));
        holder.name.setText(product.name);
        holder.name.setTypeface(FontUtils.beVietnamPro(context, 600));
        boolean multiSize = HomeSections.hasMultipleSizes(product.name);
        holder.price.setText(HomeSections.formatPrice(product.price, multiSize));
        holder.price.setTypeface(FontUtils.beVietnamPro(context, 700));
        holder.badge.setVisibility(showBestSellerBadge && position == 0 ? View.VISIBLE : View.GONE);
        holder.badge.setTypeface(FontUtils.beVietnamPro(context, 700));
        holder.addBtn.setTypeface(FontUtils.beVietnamPro(context, 700));
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onDrinkClick(product);
        });
        holder.addBtn.setOnClickListener(v -> {
            if (listener != null) listener.onAddClick(product);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView image;
        final TextView badge;
        final TextView name;
        final TextView price;
        final TextView addBtn;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            image = itemView.findViewById(R.id.drinkImage);
            badge = itemView.findViewById(R.id.drinkBadge);
            name = itemView.findViewById(R.id.drinkName);
            price = itemView.findViewById(R.id.drinkPrice);
            addBtn = itemView.findViewById(R.id.drinkAddBtn);
        }
    }
}
