
package com.coffeeshop.backend.controller;

import com.coffeeshop.backend.entity.Product;
import com.coffeeshop.backend.entity.Topping;
import com.coffeeshop.backend.entity.ProductSize;
import com.coffeeshop.backend.dto.ProductRequest;
import com.coffeeshop.backend.dto.ProductResponse;
import com.coffeeshop.backend.service.ProductService;
import com.coffeeshop.backend.service.ProductSizeService;
import com.coffeeshop.backend.service.ProductToppingService;
import com.coffeeshop.backend.service.ToppingService;
import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;
    private final ProductSizeService productSizeService;
    private final ProductToppingService productToppingService;
    private final ToppingService toppingService;

    public ProductController(
            ProductService productService,
            ProductSizeService productSizeService,
            ProductToppingService productToppingService,
            ToppingService toppingService) {
        this.productService = productService;
        this.productSizeService = productSizeService;
        this.productToppingService = productToppingService;
        this.toppingService = toppingService;
    }

    // 1. Lay tat ca san pham
    @GetMapping
    public ResponseEntity<List<ProductResponse>> getAllProducts() {
        return ResponseEntity.ok(productService.getAllProducts().stream()
                .map(this::toResponse).toList());
    }

    @GetMapping("/search")
    public ResponseEntity<Page<ProductResponse>> searchProducts(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Boolean available,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String direction) {
        return ResponseEntity.ok(productService.searchProducts(search, category,
                available, page, size, sortBy, direction).map(this::toResponse));
    }

    // 2. Lay san pham theo ID
    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> getProductById(
            @PathVariable Long id) {
        Product product = productService.getProductById(id);
        return ResponseEntity.ok(toResponse(product));
    }

    // Lay danh sach topping hoat dong
    @GetMapping("/toppings")
    public ResponseEntity<List<Topping>> getActiveToppings() {
        return ResponseEntity.ok(
            toppingService.getAllToppings().stream()
                .filter(Topping::getAvailable)
                .collect(Collectors.toList())
        );
    }

    private ProductResponse toResponse(Product product) {
        List<ProductSize> sizes = productSizeService.getSizesByProductId(product.getId());
        List<Topping> toppings = productToppingService.getToppingsByProductId(product.getId());
        return ProductResponse.fromEntity(product, sizes, toppings);
    }

    // 3. Them san pham - ADMIN
    @PostMapping
    public ResponseEntity<Product> createProduct(
            @Valid @RequestBody ProductRequest request) {

        return ResponseEntity.ok(
                productService.createProduct(request == null ? null : request.toEntity())
        );
    }

    // 4. Cap nhat san pham - ADMIN
    @PutMapping("/{id}")
    public ResponseEntity<Product> updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody ProductRequest request) {

        return ResponseEntity.ok(
                productService.updateProduct(id, request == null ? null : request.toEntity())
        );
    }

    // 5. Xoa san pham - ADMIN
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteProduct(
            @PathVariable Long id) {

        productService.deleteProduct(id);

        return ResponseEntity.ok(
                Map.of("message", "Xoa san pham thanh cong")
        );
    }
}
