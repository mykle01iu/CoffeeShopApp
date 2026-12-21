package com.coffeeshop.backend.service;

public interface PushNotificationProvider {
    void send(String fcmToken,String title,String body);
}
