package com.coffeeshop.backend.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnMissingBean(PushNotificationProvider.class)
public class DisabledPushNotificationProvider implements PushNotificationProvider {
    @Override public void send(String fcmToken,String title,String body) { /* REST-only mode: intentionally no push */ }
}
