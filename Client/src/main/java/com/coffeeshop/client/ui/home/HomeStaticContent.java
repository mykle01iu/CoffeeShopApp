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
        public final String detailTitle;
        public final String content;
        public final String publishedAt;

        public StoryItem(int imageRes, String title) {
            this(imageRes, null, title, title, "", "");
        }

        public StoryItem(int imageRes, String imageUrl, String title) {
            this(imageRes, imageUrl, title, title, "", "");
        }

        public StoryItem(int imageRes, String imageUrl, String title,
                         String detailTitle, String content, String publishedAt) {
            this.imageRes = imageRes;
            this.imageUrl = imageUrl;
            this.title = title;
            this.detailTitle = detailTitle;
            this.content = content;
            this.publishedAt = publishedAt;
        }
    }

    private HomeStaticContent() { }

    public static List<StoryItem> fromPosts(List<HomeDtos.PostDto> posts) {
        return fromPosts(posts, false);
    }

    public static List<StoryItem> fromPosts(List<HomeDtos.PostDto> posts, boolean useContent) {
        if (posts == null || posts.isEmpty()) return Collections.emptyList();
        List<StoryItem> items = new ArrayList<>();
        for (HomeDtos.PostDto post : posts) {
            if (post == null) continue;
            String titleStr = post.title == null ? "" : post.title.trim();
            String contentStr = post.content == null ? "" : post.content.trim();
            String summaryStr = post.summary == null ? "" : post.summary.trim();
            String cardText = useContent ? contentStr : titleStr;
            String detailTitle = useContent ? "" : titleStr;
            String detailBody = !contentStr.isEmpty() ? contentStr : summaryStr;
            String date = com.coffeeshop.client.model.OrderMapper.formatCreatedAt(post.publishedAt);
            items.add(new StoryItem(0, post.imageUrl, cardText, detailTitle, detailBody, date == null ? "" : date));
        }
        return items;
    }

    public static List<StoryItem> getEvents(Context context) {
        return Collections.emptyList();
    }

    public static List<StoryItem> getNews(Context context) {
        return getRecruitmentItems();
    }

    public static List<StoryItem> getRecruitmentItems() {
        List<StoryItem> items = new ArrayList<>();
        items.add(new StoryItem(
                com.coffeeshop.client.R.drawable.img_home_recruitment_1,
                null,
                "Mộc Miên tuyển gấp đồng đội: Pha chế, Phục vụ, Thu ngân",
                "Mộc Miên Coffee House tuyển dụng",
                "Mộc Miên tuyển gấp đồng đội: Pha chế, Phục vụ, Thu ngân.\n"
                        + "• Part-time & Full-time · Từ 18 tuổi\n"
                        + "• Ca linh hoạt · Được đào tạo từ đầu\n"
                        + "• Nộp hồ sơ trực tiếp tại quán hoặc nhắn fanpage.",
                ""
        ));
        return items;
    }
}
