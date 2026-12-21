package com.coffeeshop.client.ui.home;

import android.content.Context;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Dữ liệu tạm cho mục Sự kiện và Tin tức trên Trang chủ. */
public final class HomeStaticContent {
    public static final class StoryItem {
        public final int imageRes;
        public final String title;

        public StoryItem(int imageRes, String title) {
            this.imageRes = imageRes;
            this.title = title;
        }
    }

    private static final List<String> EVENT_TITLES = Arrays.asList(
            "Giáng sinh ấm – tặng ly sứ Mộc Miên cho đơn từ 2 món 🎄",
            "Mộc Miên chào chi nhánh mới 🎶"
    );

    private static final List<String> NEWS_TITLES = Arrays.asList(
            "Câu chuyện trà ô long trên những đồi chè",
            "Cà phê Cầu Đất – hạt ngon từ cao nguyên"
    );

    private HomeStaticContent() { }

    public static List<StoryItem> getEvents(Context context) {
        return buildItems(HomeImages.getEvents(context), EVENT_TITLES);
    }

    public static List<StoryItem> getNews(Context context) {
        return buildItems(HomeImages.getNews(context), NEWS_TITLES);
    }

    private static List<StoryItem> buildItems(List<Integer> images, List<String> titles) {
        List<StoryItem> items = new ArrayList<>();
        for (int i = 0; i < images.size(); i++) {
            String title = i < titles.size() ? titles.get(i) : "";
            items.add(new StoryItem(images.get(i), title));
        }
        return items;
    }
}
