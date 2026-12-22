package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.dto.ContentDtos.*;
import com.coffeeshop.backend.entity.*;
import com.coffeeshop.backend.repository.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminContentController {
    private final BannerRepository banners; private final PopupRepository popups; private final PostRepository posts;
    public AdminContentController(BannerRepository banners,PopupRepository popups,PostRepository posts){this.banners=banners;this.popups=popups;this.posts=posts;}

    @GetMapping("/banners") public List<Banner> banners(){return banners.findAll();}
    @GetMapping("/banners/{id}") public Banner banner(@PathVariable Long id){return banners.findById(id).orElseThrow(()->notFound("Banner")); }
    @PostMapping("/banners") public Banner createBanner(@Valid @RequestBody BannerRequest r){Banner b=new Banner(); apply(r,b); return banners.save(b);}
    @PutMapping("/banners/{id}") public Banner updateBanner(@PathVariable Long id,@Valid @RequestBody BannerRequest r){Banner b=banner(id);apply(r,b);return banners.save(b);}
    @DeleteMapping("/banners/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteBanner(@PathVariable Long id){banners.deleteById(id);}
    private void apply(BannerRequest r,Banner b){b.setTitle(r.title());b.setImageUrl(r.imageUrl());b.setLinkType(r.linkType());b.setLinkTarget(r.linkTarget());b.setStartAt(r.startAt());b.setEndAt(r.endAt());b.setSortOrder(r.sortOrder()==null?0:r.sortOrder());b.setAvailable(r.available()==null||r.available());}

    @GetMapping("/popups") public List<Popup> popups(){return popups.findAll();}
    @PostMapping("/popups") public Popup createPopup(@Valid @RequestBody PopupRequest r){Popup p=new Popup();apply(r,p);return popups.save(p);}
    @PutMapping("/popups/{id}") public Popup updatePopup(@PathVariable Long id,@Valid @RequestBody PopupRequest r){Popup p=popups.findById(id).orElseThrow(()->notFound("Popup"));apply(r,p);return popups.save(p);}
    @DeleteMapping("/popups/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deletePopup(@PathVariable Long id){popups.deleteById(id);}
    private void apply(PopupRequest r,Popup p){p.setTitle(r.title());p.setImageUrl(r.imageUrl());p.setDescription(r.description());p.setButtonText(r.buttonText());p.setLinkType(r.linkType());p.setLinkTarget(r.linkTarget());p.setStartAt(r.startAt());p.setEndAt(r.endAt());p.setPriority(r.priority()==null?0:r.priority());p.setDisplayFrequency(r.displayFrequency());p.setAvailable(r.available()==null||r.available());}

    @GetMapping("/posts") public List<Post> posts(){return posts.findAll();}
    @PostMapping("/posts") public Post createPost(@Valid @RequestBody PostRequest r){Post p=new Post();apply(r,p);return posts.save(p);}
    @PutMapping("/posts/{id}") public Post updatePost(@PathVariable Long id,@Valid @RequestBody PostRequest r){Post p=posts.findById(id).orElseThrow(()->notFound("Post"));apply(r,p);return posts.save(p);}
    @DeleteMapping("/posts/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deletePost(@PathVariable Long id){posts.deleteById(id);}
    private void apply(PostRequest r,Post p){p.setSlug(r.slug().toLowerCase().replace(' ','-'));p.setTitle(r.title());p.setSummary(r.summary());p.setContent(r.content());p.setImageUrl(r.imageUrl());p.setType(r.type().toUpperCase());p.setPublishedAt(r.publishedAt());p.setAvailable(r.available()==null||r.available());}
    private ResponseStatusException notFound(String name){return new ResponseStatusException(HttpStatus.NOT_FOUND,name+" not found");}
}
