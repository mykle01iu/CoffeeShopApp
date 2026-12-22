package com.coffeeshop.client.ui.home.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.coffeeshop.client.R;

import java.util.ArrayList;
import java.util.List;

/** Adapter cho banner ViewPager2 trên Trang chủ (lặp vòng khi có >1 ảnh). */
public class HomeBannerAdapter extends RecyclerView.Adapter<HomeBannerAdapter.ViewHolder> {
    public interface OnBannerClickListener {
        void onBannerClick(int realPosition);
    }

    private final List<Integer> images = new ArrayList<>();
    private final OnBannerClickListener listener;

    public HomeBannerAdapter(List<Integer> images, OnBannerClickListener listener) {
        if (images != null) this.images.addAll(images);
        this.listener = listener;
    }

    public int getRealCount() {
        return images.size();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_home_banner, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        if (images.isEmpty()) return;
        int realPos = position % images.size();
        holder.image.setImageResource(images.get(realPos));
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onBannerClick(realPos);
        });
    }

    @Override
    public int getItemCount() {
        if (images.isEmpty()) return 0;
        return images.size() > 1 ? Integer.MAX_VALUE : 1;
    }

    static final class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView image;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            image = (ImageView) itemView;
        }
    }
}
