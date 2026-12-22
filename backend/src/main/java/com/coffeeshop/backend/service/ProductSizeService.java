package com.coffeeshop.backend.service;

import com.coffeeshop.backend.dto.ProductSizeRequest;
import com.coffeeshop.backend.entity.Product;
import com.coffeeshop.backend.entity.ProductSize;
import com.coffeeshop.backend.repository.ProductRepository;
import com.coffeeshop.backend.repository.ProductSizeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

@Service
public class ProductSizeService {
    private static final BigDecimal MAX_PRICE_ADDITION = new BigDecimal("99999999.99");

    private final ProductSizeRepository productSizeRepository;
    private final ProductRepository productRepository;

    public ProductSizeService(ProductSizeRepository productSizeRepository,
                              ProductRepository productRepository) {
        this.productSizeRepository = productSizeRepository;
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public List<ProductSize> getSizesByProductId(Long productId) {
        requireProduct(productId);
        return productSizeRepository.findByProductId(productId);
    }

    @Transactional
    public ProductSize addSizeToProduct(Long productId, ProductSizeRequest request) {
        if (request == null) {
            throw badRequest("Size request is required");
        }
        Product product = requireProduct(productId);
        String size = normalizeSize(request.size());
        validatePriceAddition(request.priceAddition());
        if (productSizeRepository.existsByProductIdAndSizeIgnoreCase(productId, size)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Size is already configured for this product");
        }
        return productSizeRepository.save(ProductSize.builder()
                .product(product).size(size).priceAddition(request.priceAddition()).build());
    }

    @Transactional
    public ProductSize updateProductSize(Long id, ProductSizeRequest request) {
        if (request == null) {
            throw badRequest("Size request is required");
        }
        ProductSize size = productSizeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product size not found"));
        if (request.size() != null) {
            String normalized = normalizeSize(request.size());
            if (productSizeRepository.existsByProductIdAndSizeIgnoreCaseAndIdNot(
                    size.getProduct().getId(), normalized, id)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Size is already configured for this product");
            }
            size.setSize(normalized);
        }
        if (request.priceAddition() != null) {
            validatePriceAddition(request.priceAddition());
            size.setPriceAddition(request.priceAddition());
        }
        return productSizeRepository.save(size);
    }

    @Transactional
    public void deleteProductSize(Long id) {
        if (!productSizeRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product size not found");
        }
        productSizeRepository.deleteById(id);
    }

    private Product requireProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }

    private String normalizeSize(String value) {
        if (value == null || value.isBlank()) {
            throw badRequest("Size must be M or L");
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!normalized.equals("M") && !normalized.equals("L")) {
            throw badRequest("Size must be M or L");
        }
        return normalized;
    }

    private void validatePriceAddition(BigDecimal value) {
        if (value == null || value.signum() < 0 || value.compareTo(MAX_PRICE_ADDITION) > 0
                || value.stripTrailingZeros().scale() > 2) {
            throw badRequest("Price addition must be between 0 and 99999999.99 with at most 2 decimals");
        }
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
