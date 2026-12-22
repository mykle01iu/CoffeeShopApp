package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.dto.*;
import com.coffeeshop.backend.service.VoucherService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api")
public class VoucherController {
    private final VoucherService vouchers;
    public VoucherController(VoucherService vouchers){this.vouchers=vouchers;}
    @GetMapping("/me/vouchers") public Page<UserVoucherResponse> mine(Authentication a,@RequestParam(required=false) String status,@RequestParam(required=false) Integer page,@RequestParam(required=false) Integer size){return vouchers.myVouchers(a.getName(),status,page,size);}
    @GetMapping("/me/vouchers/{id}") public UserVoucherResponse detail(Authentication a,@PathVariable Long id){return vouchers.myVoucher(a.getName(),id);}
    @PostMapping("/me/vouchers/claim") public UserVoucherResponse claim(Authentication a,@Valid @RequestBody VoucherClaimRequest r){return vouchers.claim(a.getName(),r.code());}
    @GetMapping("/vouchers/redeemable") public List<UserVoucherResponse> redeemable(Authentication a){return vouchers.redeemable(a.getName());}
    @PostMapping("/me/vouchers/redeem") public UserVoucherResponse redeem(Authentication a,@RequestHeader("Idempotency-Key") String key,@Valid @RequestBody VoucherRedeemRequest r){return vouchers.redeem(a.getName(),r.voucherId(),key);}
}
