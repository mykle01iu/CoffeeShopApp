package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.dto.AddressRequest;
import com.coffeeshop.backend.dto.AddressResponse;
import com.coffeeshop.backend.service.AddressService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/me/addresses")
public class AddressController {
    private final AddressService addressService;

    public AddressController(AddressService addressService) {
        this.addressService = addressService;
    }

    @GetMapping
    public ResponseEntity<List<AddressResponse>> getAddresses(Authentication authentication) {
        return ResponseEntity.ok(addressService.getAddresses(authentication));
    }

    @PostMapping
    public ResponseEntity<AddressResponse> create(Authentication authentication,
                                                  @Valid @RequestBody AddressRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(addressService.create(authentication, request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<AddressResponse> update(Authentication authentication, @PathVariable Long id,
                                                  @Valid @RequestBody AddressRequest request) {
        return ResponseEntity.ok(addressService.update(authentication, id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(Authentication authentication, @PathVariable Long id) {
        addressService.delete(authentication, id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/default")
    public ResponseEntity<AddressResponse> setDefault(Authentication authentication, @PathVariable Long id) {
        return ResponseEntity.ok(addressService.setDefault(authentication, id));
    }
}
