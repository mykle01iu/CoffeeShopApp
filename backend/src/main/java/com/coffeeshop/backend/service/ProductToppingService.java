package com.coffeeshop.backend.service;

import com.coffeeshop.backend.entity.ProductTopping;
import com.coffeeshop.backend.entity.Product;
import com.coffeeshop.backend.entity.Topping;
import com.coffeeshop.backend.repository.ProductToppingRepository;
import com.coffeeshop.backend.repository.ProductRepository;
import com.coffeeshop.backend.repository.ToppingRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ProductToppingService {

    private final ProductToppingRepository productToppingRepository;
    private final ProductRepository productRepository;
    private final ToppingRepository toppingRepository;

    public ProductToppingService(
            ProductToppingRepository productToppingRepository,
            ProductRepository productRepository,
            ToppingRepository toppingRepository) {
        this.productToppingRepository = productToppingRepository;
        this.productRepository = productRepository;
        this.toppingRepository = toppingRepository;
    }

    @Transactional(readOnly = true)
    public List<Topping> getToppingsByProductId(Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found");
        }
        return productToppingRepository.findByProductId(productId)
                .stream()
                .map(ProductTopping::getTopping)
                .filter(topping -> Boolean.TRUE.equals(topping.getAvailable()))
                .collect(Collectors.toList());
    }

    @Transactional
    public ProductTopping addToppingToProduct(Long productId, Long toppingId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Không tìm thấy sản phẩm"
                ));

        Topping topping = toppingRepository.findById(toppingId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Không tìm thấy topping"
                ));

        if (!Boolean.TRUE.equals(topping.getAvailable())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Unavailable topping cannot be assigned");
        }
        if (productToppingRepository.existsByProductIdAndToppingId(productId, toppingId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Topping is already assigned to this product");
        }

        ProductTopping productTopping = ProductTopping.builder()
                .product(product)
                .topping(topping)
                .build();

        return productToppingRepository.save(productTopping);
    }

    @Transactional
    public void removeToppingFromProduct(Long productId, Long toppingId) {
        if (!productRepository.existsById(productId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found");
        }
        List<ProductTopping> toppings = productToppingRepository.findByProductId(productId);
        for (ProductTopping pt : toppings) {
            if (pt.getTopping().getId().equals(toppingId)) {
                productToppingRepository.delete(pt);
                return;
            }
        }
        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy topping cho sản phẩm này");
    }
}
