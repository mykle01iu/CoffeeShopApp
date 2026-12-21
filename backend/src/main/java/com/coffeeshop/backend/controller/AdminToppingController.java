package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.entity.Topping;
import com.coffeeshop.backend.dto.ToppingRequest;
import com.coffeeshop.backend.service.ToppingService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/toppings")
public class AdminToppingController {

    private final ToppingService toppingService;

    public AdminToppingController(ToppingService toppingService) {
        this.toppingService = toppingService;
    }

    @GetMapping
    public ResponseEntity<List<Topping>> getAllToppings() {
        return ResponseEntity.ok(toppingService.getAllToppings());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Topping> getToppingById(@PathVariable Long id) {
        return ResponseEntity.ok(toppingService.getToppingById(id));
    }

    @PostMapping
    public ResponseEntity<Topping> createTopping(@Valid @RequestBody ToppingRequest request) {
        return ResponseEntity.ok(toppingService.createTopping(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Topping> updateTopping(
            @PathVariable Long id,
            @Valid @RequestBody ToppingRequest request) {
        return ResponseEntity.ok(toppingService.updateTopping(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteTopping(@PathVariable Long id) {
        toppingService.deleteTopping(id);
        return ResponseEntity.ok(Map.of("message", "Xóa topping thành công"));
    }
}
