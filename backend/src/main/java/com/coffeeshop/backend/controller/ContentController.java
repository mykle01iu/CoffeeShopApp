package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.util.VietnamTime;

import com.coffeeshop.backend.entity.Post;
import com.coffeeshop.backend.repository.PostRepository;
import com.coffeeshop.backend.service.ContentService;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@RestController
public class ContentController {
    private final PostRepository posts;
    private final ContentService content;
    public ContentController(PostRepository posts,ContentService content){this.posts=posts;this.content=content;}
    @GetMapping("/api/posts")
    public Page<Post> list(@RequestParam(required=false)String type,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){
        Pageable pageable=PageRequest.of(Math.max(0,page),Math.min(50,size),Sort.by(Sort.Direction.DESC,"publishedAt"));
        LocalDateTime now=VietnamTime.now();
        return type==null||type.isBlank()?posts.findByAvailableTrueAndPublishedAtLessThanEqual(now,pageable):
                posts.findByAvailableTrueAndPublishedAtLessThanEqualAndType(now,type.toUpperCase(),pageable);
    }
    @GetMapping("/api/posts/{slug}")
    public Post detail(@PathVariable String slug){
        Post post=posts.findBySlug(slug).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Post not found"));
        if(!Boolean.TRUE.equals(post.getAvailable())||post.getPublishedAt()==null||post.getPublishedAt().isAfter(VietnamTime.now()))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Post not found");
        return post;
    }
}
