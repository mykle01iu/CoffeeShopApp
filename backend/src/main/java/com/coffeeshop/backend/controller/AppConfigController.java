package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.entity.AppConfig;
import com.coffeeshop.backend.repository.AppConfigRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class AppConfigController {
    private final AppConfigRepository configs;
    public AppConfigController(AppConfigRepository configs){this.configs=configs;}
    @GetMapping("/api/app-config")
    public AppConfig publicConfig(){return configs.findById(1).orElseGet(AppConfig::new);}
    @GetMapping("/api/admin/app-config")
    public AppConfig adminGet(Authentication a){requireAdmin(a);return publicConfig();}
    @PutMapping("/api/admin/app-config")
    public AppConfig adminPut(Authentication a,@RequestBody @Valid AppConfig request){requireAdmin(a);request.setId(1);return configs.save(request);}
    private void requireAdmin(Authentication a){if(a==null||a.getAuthorities().stream().noneMatch(x->x.getAuthority().equals("ROLE_ADMIN")))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Admin required");}
}
