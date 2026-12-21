package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.entity.Notification;
import com.coffeeshop.backend.service.NotificationService;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/me/notifications")
public class NotificationController {
    private final NotificationService notifications;
    public NotificationController(NotificationService notifications){this.notifications=notifications;}
    @GetMapping public Page<Notification> list(Authentication a,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return notifications.forUser(a.getName(),page,size);}
    @GetMapping("/unread-count") public Map<String,Long> unread(Authentication a){return Map.of("unreadCount",notifications.unread(a.getName()));}
    @PatchMapping("/{id}/read") public void read(Authentication a,@PathVariable Long id){notifications.markRead(a.getName(),id);}
    @PatchMapping("/read-all") public void readAll(Authentication a){notifications.markAllRead(a.getName());}
}
