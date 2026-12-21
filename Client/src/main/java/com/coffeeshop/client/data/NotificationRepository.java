package com.coffeeshop.client.data;

import androidx.annotation.Nullable;

import com.coffeeshop.client.model.AppNotification;
import com.coffeeshop.client.model.NotificationType;

import java.util.List;

/** Kho dữ liệu thông báo trong ứng dụng. */
public interface NotificationRepository {

    List<AppNotification> getNotifications(int page, @Nullable NotificationType type);

    int getUnreadCount();

    void markRead(String id);

    void markAllRead();

    void addLocalNotification(NotificationType type, String title, String body, String link);
}
