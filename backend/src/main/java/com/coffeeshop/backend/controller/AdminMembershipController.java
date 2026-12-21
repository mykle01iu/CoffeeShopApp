package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.dto.*;
import com.coffeeshop.backend.service.LoyaltyService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminMembershipController {
    private final LoyaltyService loyalty;
    public AdminMembershipController(LoyaltyService loyalty) { this.loyalty = loyalty; }

    @GetMapping("/members")
    public Page<AdminMemberResponse> members(Authentication authentication,
            @RequestParam(required = false) String search, @RequestParam(required = false) String tier,
            @RequestParam(required = false) Integer page, @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy, @RequestParam(required = false) String direction) {
        return loyalty.adminMembers(authentication, search, tier, page, size, sortBy, direction);
    }

    @GetMapping("/members/{memberCode}")
    public AdminMemberResponse member(Authentication authentication, @PathVariable String memberCode) {
        return loyalty.adminMember(authentication, memberCode);
    }

    @GetMapping("/members/resolve")
    public AdminMemberResponse resolveQr(Authentication authentication, @RequestParam String code) {
        return loyalty.resolveMemberQr(authentication, code);
    }

    @GetMapping("/members/{memberCode}/beans/history")
    public Page<BeanTransactionResponse> memberHistory(Authentication authentication, @PathVariable String memberCode,
            @RequestParam(required = false) Integer page, @RequestParam(required = false) Integer size) {
        return loyalty.adminHistory(authentication, memberCode, page, size);
    }

    @PostMapping("/members/{memberCode}/beans")
    public BeanTransactionResponse adjust(Authentication authentication, @PathVariable String memberCode,
            @RequestHeader("Idempotency-Key") String idempotencyKey, @Valid @RequestBody BeanAdjustmentRequest request) {
        return loyalty.adjust(authentication, memberCode, request.amount(), request.reason(), idempotencyKey);
    }

    @GetMapping("/tiers")
    public List<TierResponse> tiers(Authentication authentication) { return loyalty.adminTiers(authentication); }

    @PutMapping("/tiers/{id}")
    public TierResponse updateTier(Authentication authentication, @PathVariable Long id,
                                   @Valid @RequestBody TierUpdateRequest request) {
        return loyalty.updateTier(authentication, id, request);
    }
}
