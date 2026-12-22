package com.coffeeshop.client.ui.home;

import android.content.Context;

import com.coffeeshop.client.data.remote.dto.HomeDtos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Mô hình Sự kiện và Tin tức trên Trang chủ, lấy từ API GET /api/home. */
public final class HomeStaticContent {
    public static final class StoryItem {
        public final int imageRes;
        public final String imageUrl;
        public final String title;

        public StoryItem(int imageRes, String title) {
            this(imageRes, null, title);
        }

        public StoryItem(int imageRes, String imageUrl, String title) {
            this.imageRes = imageRes;
            this.imageUrl = imageUrl;
            this.title = title;
        }
    }

    private HomeStaticContent() { }

    public static List<StoryItem> fromPosts(List<HomeDtos.PostDto> posts) {
        if (posts == null || posts.isEmpty()) return Collections.emptyList();
        List<StoryItem> items = new ArrayList<>();
        for (HomeDtos.PostDto post : posts) {
            if (post == null) continue;
            items.add(new StoryItem(0, post.imageUrl, post.title == null ? "" : post.title));
        }
        return items;
    }

    public static List<StoryItem> getEvents(Context context) {
        return Collections.emptyList();
    }

    public static List<StoryItem> getNews(Context context) {
        return Collections.emptyList();
    }
}
