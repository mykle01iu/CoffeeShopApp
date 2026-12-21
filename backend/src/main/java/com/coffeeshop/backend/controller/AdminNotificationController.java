package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.entity.Notification;
import com.coffeeshop.backend.repository.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/notifications")
public class AdminNotificationController {
    private final NotificationRepository notifications;
    private final com.coffeeshop.backend.service.NotificationService service;
    private final UserRepository users;
    public AdminNotificationController(NotificationRepository notifications,com.coffeeshop.backend.service.NotificationService service,UserRepository users){this.notifications=notifications;this.service=service;this.users=users;}
    @GetMapping public Object list(){return notifications.findAll();}
    @PostMapping public Notification send(Authentication a,@RequestBody Map<String,Object> body){
        String title=(String)body.get("title");String message=(String)body.get("body");String type=(String)body.getOrDefault("type","SYSTEM");
        String target=(String)body.getOrDefault("target","ALL");String tier=(String)body.get("tier");Number userId=(Number)body.get("userId");
        if("ALL".equalsIgnoreCase(target)) return service.createSystem(title,message,type,(String)body.get("referenceType"),body.get("referenceId")==null?null:String.valueOf(body.get("referenceId")));
        if("TIER".equalsIgnoreCase(target)){return service.createSystem(title,message,type,(String)body.get("referenceType"),body.get("referenceId")==null?null:String.valueOf(body.get("referenceId")),tier,"ADMIN:TIER:"+tier+":"+System.currentTimeMillis());}
        if(userId!=null){var u=users.findById(userId.longValue()).orElseThrow();return service.create(u,title,message,type,(String)body.get("referenceType"),body.get("referenceId")==null?null:String.valueOf(body.get("referenceId")));}
        throw new IllegalArgumentException("Invalid notification target");
    }
}
