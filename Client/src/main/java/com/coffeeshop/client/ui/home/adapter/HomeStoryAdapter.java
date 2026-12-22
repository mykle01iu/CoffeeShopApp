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
import com.coffeeshop.client.ui.common.FontUtils;
import com.coffeeshop.client.ui.home.HomeStaticContent;

import java.util.ArrayList;
import java.util.List;

/** Adapter cho mục Sự kiện và Tin tức trên Trang chủ. */
public class HomeStoryAdapter extends RecyclerView.Adapter<HomeStoryAdapter.ViewHolder> {
    public interface Listener {
        void onStoryClick(HomeStaticContent.StoryItem item);
    }

    private final List<HomeStaticContent.StoryItem> items = new ArrayList<>();
    private final Listener listener;

    public HomeStoryAdapter(List<HomeStaticContent.StoryItem> items, Listener listener) {
        if (items != null) this.items.addAll(items);
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_home_story, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        HomeStaticContent.StoryItem item = items.get(position);
        Context context = holder.itemView.getContext();
        if (item.imageUrl != null && !item.imageUrl.trim().isEmpty()) {
            com.bumptech.glide.Glide.with(holder.image)
                    .load(item.imageUrl)
                    .placeholder(R.drawable.ic_menu)
                    .error(R.drawable.ic_menu)
                    .centerCrop()
                    .into(holder.image);
        } else if (item.imageRes != 0) {
            com.bumptech.glide.Glide.with(holder.image).clear(holder.image);
            holder.image.setImageResource(item.imageRes);
        } else {
            com.bumptech.glide.Glide.with(holder.image).clear(holder.image);
            holder.image.setImageResource(R.drawable.ic_menu);
        }
        holder.title.setText(item.title);
        holder.title.setTypeface(FontUtils.beVietnamPro(context, 600));
        holder.title.setVisibility(item.title == null || item.title.isEmpty() ? View.GONE : View.VISIBLE);
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onStoryClick(item);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView image;
        final TextView title;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            image = itemView.findViewById(R.id.storyImage);
            title = itemView.findViewById(R.id.storyTitle);
        }
    }
}
