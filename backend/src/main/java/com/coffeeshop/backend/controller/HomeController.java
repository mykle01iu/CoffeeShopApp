package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.util.VietnamTime;

import com.coffeeshop.backend.entity.*;
import com.coffeeshop.backend.repository.*;
import com.coffeeshop.backend.service.ContentService;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/home")
public class HomeController {
    private final ContentService content;
    private final ProductRepository products;
    private final CategoryRepository categories;
    private final PostRepository posts;
    private final OrderRepository orders;
    public HomeController(ContentService content,ProductRepository products,CategoryRepository categories,PostRepository posts,OrderRepository orders){this.content=content;this.products=products;this.categories=categories;this.posts=posts;this.orders=orders;}

    @GetMapping
    public Map<String,Object> home(){
        LocalDateTime now=VietnamTime.now();
        List<Product> available=products.findByAvailableTrue();
        List<Product> newProducts=available.stream().filter(p->Boolean.TRUE.equals(p.getIsNew())).limit(12).toList();
        List<Product> bestSellers=available.stream().filter(p->Boolean.TRUE.equals(p.getIsBestseller())).limit(12).toList();
        List<Product> top=topSelling(available);
        List<Post> promotion=posts.findByAvailableTrueAndPublishedAtLessThanEqual(now,org.springframework.data.domain.PageRequest.of(0,6)).stream().filter(p->"PROMOTION".equals(p.getType())).toList();
        List<Post> events=posts.findByAvailableTrueAndPublishedAtLessThanEqual(now,org.springframework.data.domain.PageRequest.of(0,6)).stream().filter(p->"EVENT".equals(p.getType())).toList();
        List<Post> news=posts.findByAvailableTrueAndPublishedAtLessThanEqual(now,org.springframework.data.domain.PageRequest.of(0,6)).stream().filter(p->"NEWS".equals(p.getType())).toList();
        Map<String,Object> response=new LinkedHashMap<>();
        response.put("banners",content.activeBanners(now));
        response.put("popup",content.activePopup(now));
        response.put("categories",categories.findAll());
        response.put("newProducts",newProducts); response.put("bestSellers",bestSellers);
        response.put("topSellingProducts",top); response.put("recommendations",top.isEmpty()?newProducts:top);
        response.put("featuredProducts",available.stream().filter(p->Boolean.TRUE.equals(p.getIsBestseller())||Boolean.TRUE.equals(p.getIsNew())).limit(12).toList());
        response.put("promotions",promotion); response.put("events",events); response.put("news",news);
        return response;
    }
    private List<Product> topSelling(List<Product> available){
        Map<Long,Product> byId=new HashMap<>();
        available.forEach(p->byId.put(p.getId(),p));
        List<Product> result=new ArrayList<>();
        for(Object[] row:orders.findTopSellingSince(VietnamTime.now().minusDays(30))){
            Product p=byId.get(((Number)row[0]).longValue());
            if(p!=null){result.add(p);if(result.size()==12)break;}
        }
        return result;
    }
}
