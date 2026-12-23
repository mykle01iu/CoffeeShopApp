package com.coffeeshop.backend.service;

import com.coffeeshop.backend.util.VietnamTime;

import com.coffeeshop.backend.entity.Banner;
import com.coffeeshop.backend.entity.Popup;
import com.coffeeshop.backend.repository.BannerRepository;
import com.coffeeshop.backend.repository.PopupRepository;
import com.coffeeshop.backend.repository.PostRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ContentServiceTest {
    @Test void filtersBannerAndPopupWindowsAndPopupPriority(){
        BannerRepository banners=mock(BannerRepository.class);
        PopupRepository popups=mock(PopupRepository.class);
        LocalDateTime now=VietnamTime.now();
        Banner active=new Banner();active.setAvailable(true);active.setStartAt(now.minusDays(1));active.setEndAt(now.plusDays(1));
        Banner future=new Banner();future.setAvailable(true);future.setStartAt(now.plusDays(1));
        Banner expired=new Banner();expired.setAvailable(true);expired.setEndAt(now.minusDays(1));
        when(banners.findByAvailableTrueOrderBySortOrderAsc()).thenReturn(List.of(active,future,expired));
        Popup low=new Popup();low.setPriority(1);low.setStartAt(now.minusDays(1));low.setEndAt(now.plusDays(1));
        Popup high=new Popup();high.setPriority(10);high.setStartAt(now.minusDays(1));high.setEndAt(now.plusDays(1));
        when(popups.findByAvailableTrueOrderByPriorityDesc()).thenReturn(List.of(high,low));
        ContentService service=new ContentService(banners,popups,mock(PostRepository.class));

        assertEquals(1,service.activeBanners(now).size());
        assertSame(high,service.activePopup(now));
    }
}
