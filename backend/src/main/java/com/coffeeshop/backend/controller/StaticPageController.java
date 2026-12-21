package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.entity.StaticPage;
import com.coffeeshop.backend.repository.StaticPageRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@RestController
public class StaticPageController {
    private final StaticPageRepository pages;
    public StaticPageController(StaticPageRepository pages){this.pages=pages;}
    @GetMapping("/api/pages/{slug}")
    public StaticPage publicPage(@PathVariable String slug){return pages.findBySlugIgnoreCaseAndAvailableTrue(slug).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Page not found")); }
    @GetMapping("/api/admin/pages")
    public List<StaticPage> adminList(Authentication a){requireAdmin(a);return pages.findAll();}
    @PostMapping("/api/admin/pages")
    public StaticPage adminCreate(Authentication a,@RequestBody StaticPage page){requireAdmin(a);return pages.save(page);}
    @PutMapping("/api/admin/pages/{id}")
    public StaticPage adminUpdate(Authentication a,@PathVariable Long id,@RequestBody StaticPage page){requireAdmin(a);StaticPage existing=pages.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Page not found"));existing.setSlug(page.getSlug());existing.setTitle(page.getTitle());existing.setContent(page.getContent());existing.setAvailable(page.getAvailable());existing.setReviewConfirmed(page.getReviewConfirmed());return pages.save(existing);}
    private void requireAdmin(Authentication a){if(a==null||a.getAuthorities().stream().noneMatch(x->x.getAuthority().equals("ROLE_ADMIN")))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Admin required");}
}
