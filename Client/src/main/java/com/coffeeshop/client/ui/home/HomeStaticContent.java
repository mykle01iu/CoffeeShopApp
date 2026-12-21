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
            "Giáng Sinh an lành – Giảm 10% tổng hóa đơn duy nhất ngày 25.12 🎄",
            "Mộc Miên khai trương cơ sở Hải Phòng – Hẹn gặp bạn ngày 10.01.2026 🎉"
    );

    private static final List<String> NEWS_TITLES = Arrays.asList(
            "Mộc Miên tuyển gấp đồng đội: Pha chế · Phục vụ · Thu ngân (Part-time & Full-time)"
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
