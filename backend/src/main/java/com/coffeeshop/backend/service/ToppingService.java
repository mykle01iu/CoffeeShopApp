package com.coffeeshop.backend.service;

import com.coffeeshop.backend.dto.ToppingRequest;
import com.coffeeshop.backend.entity.Topping;
import com.coffeeshop.backend.repository.ProductToppingRepository;
import com.coffeeshop.backend.repository.ToppingRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ToppingService {
    private static final BigDecimal MAX_PRICE = new BigDecimal("99999999.99");
    private final ToppingRepository toppingRepository;
    private final ProductToppingRepository productToppingRepository;

    public ToppingService(ToppingRepository toppingRepository, ProductToppingRepository productToppingRepository) {
        this.toppingRepository = toppingRepository;
        this.productToppingRepository = productToppingRepository;
    }

    @Transactional(readOnly = true)
    public List<Topping> getAllToppings() {
        return toppingRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Topping getToppingById(Long id) {
        return toppingRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Topping not found"));
    }

    @Transactional
    public Topping createTopping(ToppingRequest request) {
        if (request == null || request.name() == null || request.name().isBlank()) {
            throw badRequest("Topping name is required");
        }
        String name = request.name().trim();
        if (name.length() > 100) {
            throw badRequest("Topping name must be at most 100 characters");
        }
        validatePrice(request.price());
        return toppingRepository.save(Topping.builder()
                .name(name)
                .description(request.description())
                .price(request.price())
                .available(request.available() == null || request.available())
                .build());
    }

    @Transactional
    public Topping updateTopping(Long id, ToppingRequest request) {
        if (request == null) {
            throw badRequest("Topping data is required");
        }
        Topping topping = getToppingById(id);
        if (request.name() != null) {
            String name = request.name().trim();
            if (name.isEmpty() || name.length() > 100) {
                throw badRequest("Topping name must contain 1 to 100 characters");
            }
            topping.setName(name);
        }
        if (request.description() != null) {
            topping.setDescription(request.description());
        }
        if (request.price() != null) {
            validatePrice(request.price());
            topping.setPrice(request.price());
        }
        if (request.available() != null) {
            topping.setAvailable(request.available());
        }
        return toppingRepository.save(topping);
    }

    @Transactional
    public void deleteTopping(Long id) {
        getToppingById(id);
        if (productToppingRepository.existsByToppingId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Topping is assigned to products; set available=false to hide it");
        }
        toppingRepository.deleteById(id);
    }

    private void validatePrice(BigDecimal price) {
        if (price == null || price.signum() < 0 || price.compareTo(MAX_PRICE) > 0
                || price.stripTrailingZeros().scale() > 2) {
            throw badRequest("Price must be between 0 and 99999999.99 with at most 2 decimals");
        }
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
