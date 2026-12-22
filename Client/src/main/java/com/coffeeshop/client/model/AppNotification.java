package com.coffeeshop.client.model;

/** Thông báo của người dùng (đơn hàng, ưu đãi, hạng thành viên, tin tức). */
public final class AppNotification {
    public final String id;
    public final NotificationType type;
    public final String title;
    public final String body;
    public final String link;
    public final long createdAt;
    public final boolean read;

    public AppNotification(String id, NotificationType type, String title, String body,
                           String link, long createdAt, boolean read) {
        this.id = id == null ? "" : id;
        this.type = type == null ? NotificationType.NEWS : type;
        this.title = title == null ? "" : title;
        this.body = body == null ? "" : body;
        this.link = link == null ? "home" : link;
        this.createdAt = createdAt;
        this.read = read;
    }

    public AppNotification withRead(boolean isRead) {
        return new AppNotification(id, type, title, body, link, createdAt, isRead);
    }
}
