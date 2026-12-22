package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.entity.UserDevice;
import com.coffeeshop.backend.repository.UserDeviceRepository;
import com.coffeeshop.backend.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/me/devices")
public class UserDeviceController {
    private final UserDeviceRepository devices; private final UserRepository users;
    public UserDeviceController(UserDeviceRepository devices,UserRepository users){this.devices=devices;this.users=users;}
    @PostMapping public Map<String,Object> register(Authentication a,@RequestBody Map<String,String> body){
        var user=users.findByEmail(a.getName()).orElseThrow();
        String token=body.get("fcmToken");String platform=body.get("platform");
        if(token==null||token.isBlank()||platform==null||platform.isBlank())throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"fcmToken and platform are required");
        devices.findByUser_IdAndFcmToken(user.getId(),token).ifPresent(d->{d.setActive(true);d.setPlatform(platform);devices.save(d);});
        if(devices.findByUser_IdAndFcmToken(user.getId(),token).isEmpty()){UserDevice d=new UserDevice();d.setUser(user);d.setFcmToken(token);d.setPlatform(platform);d.setActive(true);devices.save(d);}
        return Map.of("message","Device registered");
    }
    @DeleteMapping("/{id}") public void delete(Authentication a,@PathVariable Long id){
        var user=users.findByEmail(a.getName()).orElseThrow();
        var d=devices.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Device not found"));
        if(!d.getUser().getId().equals(user.getId()))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Device not owned");
        d.setActive(false);devices.save(d);
    }
}
