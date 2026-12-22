package com.coffeeshop.client.data.remote.dto;

import java.util.List;

/** DTO phân trang Spring Page và thông báo (Phase 9). */
public final class NotificationDtos {
    private NotificationDtos() { }

    public static final class SpringPageDto<T> {
        public List<T> content;
        public int number;
        public int size;
        public long totalElements;
        public int totalPages;
        public boolean last;
    }

    public static final class NotificationItemDto {
        public Long id;
        public String type;
        public String title;
        public String body;
        public String link;
        public String createdAt;
        public Boolean read;
    }

    public static final class UnreadCountDto {
        public long unreadCount;
        public long count;
    }
}
