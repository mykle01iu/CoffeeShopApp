package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.dto.MembershipResponse;
import com.coffeeshop.backend.dto.TierResponse;
import com.coffeeshop.backend.dto.BeanTransactionResponse;
import com.coffeeshop.backend.service.LoyaltyService;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
public class MembershipController {
    private final LoyaltyService loyalty;
    public MembershipController(LoyaltyService loyalty) { this.loyalty = loyalty; }

    @GetMapping("/api/me/membership")
    public MembershipResponse membership(Authentication authentication) { return loyalty.myMembership(authentication); }

    @GetMapping("/api/me/beans/history")
    public Page<BeanTransactionResponse> history(Authentication authentication,
            @RequestParam(required = false) Integer page, @RequestParam(required = false) Integer size) {
        return loyalty.myHistory(authentication, page, size);
    }

    @GetMapping("/api/tiers")
    public List<TierResponse> tiers() { return loyalty.publicTiers(); }
}
