package com.coffeeshop.backend.service;

import com.coffeeshop.backend.entity.*;
import com.coffeeshop.backend.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ContentService {
    private final BannerRepository banners;
    private final PopupRepository popups;
    private final PostRepository posts;
    public ContentService(BannerRepository banners,PopupRepository popups,PostRepository posts){this.banners=banners;this.popups=popups;this.posts=posts;}
    @Transactional(readOnly=true)
    public List<Banner> activeBanners(LocalDateTime now){
        return banners.findByAvailableTrueOrderBySortOrderAsc().stream()
                .filter(b->(b.getStartAt()==null||!now.isBefore(b.getStartAt()))&&(b.getEndAt()==null||now.isBefore(b.getEndAt()))).limit(10).toList();
    }
    @Transactional(readOnly=true)
    public Popup activePopup(LocalDateTime now){
        return popups.findByAvailableTrueOrderByPriorityDesc().stream()
                .filter(p->(p.getStartAt()==null||!now.isBefore(p.getStartAt()))&&(p.getEndAt()==null||now.isBefore(p.getEndAt()))).findFirst().orElse(null);
    }
}
