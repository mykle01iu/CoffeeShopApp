package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.dto.*;
import com.coffeeshop.backend.service.CafeTableService;
import com.coffeeshop.backend.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
public class CafeTableController {
    private final CafeTableService tables;
    private final OrderService orders;
    public CafeTableController(CafeTableService tables, OrderService orders) { this.tables = tables; this.orders = orders; }

    @GetMapping("/api/stores/{storeId}/tables")
    public List<CafeTableResponse> publicTables(@PathVariable Long storeId) { return tables.publicTables(storeId); }

    @GetMapping("/api/tables/resolve")
    public ResolvedTableResponse resolve(@RequestParam String code) { return tables.resolve(code); }

    @GetMapping("/api/admin/tables")
    public List<CafeTableResponse> adminTables(@RequestParam(required = false) Long storeId,
                                                @RequestParam(required = false) Boolean available,
                                                @RequestParam(required = false) String serviceStatus) {
        return tables.adminTables(storeId, available, serviceStatus);
    }
    @PostMapping("/api/admin/tables")
    public ResponseEntity<CafeTableResponse> create(@Valid @RequestBody CafeTableRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(tables.create(request));
    }
    @PutMapping("/api/admin/tables/{id}")
    public CafeTableResponse update(@PathVariable Long id, @Valid @RequestBody CafeTableRequest request) {
        return tables.update(id, request);
    }
    @DeleteMapping("/api/admin/tables/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) { tables.delete(id); return ResponseEntity.noContent().build(); }
    @GetMapping("/api/admin/tables/{id}/orders")
    public List<OrderResponse> tableOrders(@PathVariable Long id) { return orders.getAdminOrdersForTable(id); }
}
