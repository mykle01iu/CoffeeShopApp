package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.entity.SePayTransaction;
import com.coffeeshop.backend.repository.SePayTransactionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/payments/sepay/transactions")
public class SePayReconciliationController {
    private final SePayTransactionRepository receipts;
    public SePayReconciliationController(SePayTransactionRepository receipts) { this.receipts = receipts; }
    @GetMapping
    public Page<SePayTransaction> list(@RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "20") int size) {
        return receipts.findAll(PageRequest.of(Math.max(0, page), Math.max(1, Math.min(size, 100)),
                Sort.by(Sort.Direction.DESC, "receivedAt", "id")));
    }
}
