package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.entity.ProductSize;
import com.coffeeshop.backend.entity.Topping;
import com.coffeeshop.backend.dto.ProductSizeRequest;
import com.coffeeshop.backend.dto.ProductToppingRequest;
import com.coffeeshop.backend.service.ProductSizeService;
import com.coffeeshop.backend.service.ProductToppingService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/products")
public class AdminProductDetailController {

    private final ProductSizeService productSizeService;
    private final ProductToppingService productToppingService;

    public AdminProductDetailController(
            ProductSizeService productSizeService,
            ProductToppingService productToppingService) {
        this.productSizeService = productSizeService;
        this.productToppingService = productToppingService;
    }

    // === Product Sizes ===

    @GetMapping("/{productId}/sizes")
    public ResponseEntity<List<ProductSize>> getProductSizes(@PathVariable Long productId) {
        return ResponseEntity.ok(productSizeService.getSizesByProductId(productId));
    }

    @PostMapping("/{productId}/sizes")
    public ResponseEntity<ProductSize> addProductSize(
            @PathVariable Long productId,
            @Valid @RequestBody ProductSizeRequest request) {
        return ResponseEntity.ok(productSizeService.addSizeToProduct(productId, request));
    }

    @PutMapping("/sizes/{sizeId}")
    public ResponseEntity<ProductSize> updateProductSize(
            @PathVariable Long sizeId,
            @Valid @RequestBody ProductSizeRequest request) {
        return ResponseEntity.ok(productSizeService.updateProductSize(sizeId, request));
    }

    @DeleteMapping("/sizes/{sizeId}")
    public ResponseEntity<Map<String, String>> deleteProductSize(@PathVariable Long sizeId) {
        productSizeService.deleteProductSize(sizeId);
        return ResponseEntity.ok(Map.of("message", "Xóa kích cỡ thành công"));
    }

    // === Product Toppings ===

    @GetMapping("/{productId}/toppings")
    public ResponseEntity<List<Topping>> getProductToppings(@PathVariable Long productId) {
        return ResponseEntity.ok(productToppingService.getToppingsByProductId(productId));
    }

    @PostMapping("/{productId}/toppings")
    public ResponseEntity<Map<String, String>> addToppingToProduct(
            @PathVariable Long productId,
            @Valid @RequestBody ProductToppingRequest request) {
        productToppingService.addToppingToProduct(productId, request.toppingId());
        return ResponseEntity.ok(Map.of("message", "Thêm topping thành công"));
    }

    @DeleteMapping("/{productId}/toppings/{toppingId}")
    public ResponseEntity<Map<String, String>> removeToppingFromProduct(
            @PathVariable Long productId,
            @PathVariable Long toppingId) {
        productToppingService.removeToppingFromProduct(productId, toppingId);
        return ResponseEntity.ok(Map.of("message", "Xóa topping thành công"));
    }
}
