package com.coffeeshop.backend.service;

import com.coffeeshop.backend.entity.*;
import com.coffeeshop.backend.repository.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;

@Service
public class NotificationService {
    private final NotificationRepository notifications;
    private final NotificationReadRepository reads;
    private final UserRepository users;
    public NotificationService(NotificationRepository notifications,NotificationReadRepository reads,UserRepository users){this.notifications=notifications;this.reads=reads;this.users=users;}

    @Transactional
    public Notification create(User user,String title,String body,String type,String refType,String refId){
        Notification n=new Notification();n.setUser(user);n.setTitle(title);n.setBody(body);n.setType(type);n.setReferenceType(refType);n.setReferenceId(refId);
        return notifications.save(n);
    }
    @Transactional
    public Notification create(User user,String title,String body,String type,String refType,String refId,String eventKey){
        if(eventKey!=null&&notifications.existsByEventKey(eventKey))return null;
        Notification n=new Notification();n.setUser(user);n.setTitle(title);n.setBody(body);n.setType(type);
        n.setReferenceType(refType);n.setReferenceId(refId);n.setEventKey(eventKey);
        try{return notifications.saveAndFlush(n);}catch(DataIntegrityViolationException ex){return null;}
    }
    @Transactional
    public Notification createSystem(String title,String body,String type,String refType,String refId){
        Notification n=new Notification();n.setTitle(title);n.setBody(body);n.setType(type);n.setReferenceType(refType);n.setReferenceId(refId);
        return notifications.save(n);
    }
    @Transactional
    public Notification createSystem(String title,String body,String type,String refType,String refId,String audienceTier,String eventKey){
        if(eventKey!=null&&notifications.existsByEventKey(eventKey))return null;
        Notification n=new Notification();n.setTitle(title);n.setBody(body);n.setType(type);
        n.setReferenceType(refType);n.setReferenceId(refId);n.setAudienceTier(audienceTier);n.setEventKey(eventKey);
        try{return notifications.saveAndFlush(n);}catch(DataIntegrityViolationException ex){return null;}
    }
    @Transactional(readOnly=true)
    public Page<Notification> forUser(String email,int page,int size){
        User u=users.findByEmail(email).orElseThrow();
        return notifications.findForUser(u.getId(),u.getTier(),PageRequest.of(Math.max(0,page),Math.min(50,size),Sort.by(Sort.Direction.DESC,"createdAt")));
    }
    @Transactional(readOnly=true)
    public long unread(String email){
        User u=users.findByEmail(email).orElseThrow();
        return notifications.countForUser(u.getId(),u.getTier())-reads.countByUser_Id(u.getId());
    }
    @Transactional
    public void markRead(String email,Long id){
        User u=users.findByEmail(email).orElseThrow();
        Notification n=notifications.findById(id).orElseThrow();
        if(n.getUser()!=null&&!n.getUser().getId().equals(u.getId()))throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN,"Notification not owned");
        if(n.getUser()==null&&n.getAudienceTier()!=null&&!n.getAudienceTier().equalsIgnoreCase(u.getTier()))
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN,"Notification not available");
        if(reads.findByNotification_IdAndUser_Id(id,u.getId()).isEmpty()){
            NotificationRead r=new NotificationRead();r.setNotification(n);r.setUser(u);reads.save(r);
        }
    }
    @Transactional
    public void markAllRead(String email){
        User u=users.findByEmail(email).orElseThrow();
        notifications.findForUser(u.getId(),u.getTier(),PageRequest.of(0,1000)).forEach(n->{
            if(reads.findByNotification_IdAndUser_Id(n.getId(),u.getId()).isEmpty()){
                NotificationRead r=new NotificationRead();r.setNotification(n);r.setUser(u);reads.save(r);
            }
        });
    }
}
