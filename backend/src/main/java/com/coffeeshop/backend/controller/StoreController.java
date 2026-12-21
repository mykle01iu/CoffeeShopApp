package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.dto.StoreRequest;
import com.coffeeshop.backend.dto.StoreResponse;
import com.coffeeshop.backend.service.StoreService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
public class StoreController {
    private final StoreService service;
    public StoreController(StoreService service) { this.service = service; }

    @GetMapping("/api/stores") public List<StoreResponse> stores() { return service.publicStores(); }
    @GetMapping("/api/stores/{id}") public StoreResponse store(@PathVariable Long id) { return service.publicStore(id); }
    @GetMapping("/api/admin/stores") public List<StoreResponse> adminStores() { return service.adminStores(); }
    @PostMapping("/api/admin/stores") public ResponseEntity<StoreResponse> create(@Valid @RequestBody StoreRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }
    @PutMapping("/api/admin/stores/{id}") public StoreResponse update(@PathVariable Long id, @Valid @RequestBody StoreRequest request) {
        return service.update(id, request);
    }
    @DeleteMapping("/api/admin/stores/{id}") public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id); return ResponseEntity.noContent().build();
    }
}
