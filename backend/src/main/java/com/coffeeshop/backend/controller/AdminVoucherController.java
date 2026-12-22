package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.dto.*;
import com.coffeeshop.backend.service.VoucherService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/admin/vouchers")
public class AdminVoucherController {
    private final VoucherService vouchers;
    public AdminVoucherController(VoucherService vouchers){this.vouchers=vouchers;}
    @GetMapping public Page<VoucherResponse> list(org.springframework.security.core.Authentication a,@RequestParam(required=false) String search,@RequestParam(required=false) Boolean available,@RequestParam(required=false) Integer page,@RequestParam(required=false) Integer size){return vouchers.adminList(a,search,available,page,size);}
    @GetMapping("/{id}") public VoucherResponse get(org.springframework.security.core.Authentication a,@PathVariable Long id){return vouchers.adminGet(a,id);}
    @PostMapping public VoucherResponse create(org.springframework.security.core.Authentication a,@Valid @RequestBody VoucherRequest r){return vouchers.adminCreate(a,r);}
    @PutMapping("/{id}") public VoucherResponse update(org.springframework.security.core.Authentication a,@PathVariable Long id,@Valid @RequestBody VoucherRequest r){return vouchers.adminUpdate(a,id,r);}
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(org.springframework.security.core.Authentication a,@PathVariable Long id){vouchers.adminDelete(a,id);}
    @GetMapping("/{id}/usage") public List<VoucherUsageResponse> usage(org.springframework.security.core.Authentication a,@PathVariable Long id){return vouchers.usage(a,id);}
    @PostMapping("/gift") @ResponseStatus(HttpStatus.CREATED) public UserVoucherResponse gift(org.springframework.security.core.Authentication a,@Valid @RequestBody AdminVoucherGiftRequest r){return vouchers.gift(a,r.memberCode(),r.voucherId());}
}
