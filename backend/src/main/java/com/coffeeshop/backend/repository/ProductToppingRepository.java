package com.coffeeshop.backend.repository;

import com.coffeeshop.backend.entity.ProductTopping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductToppingRepository extends JpaRepository<ProductTopping, Long> {
    List<ProductTopping> findByProductId(Long productId);
    boolean existsByProductIdAndToppingId(Long productId, Long toppingId);
    boolean existsByToppingId(Long toppingId);
    java.util.Optional<ProductTopping> findByProductIdAndToppingId(Long productId, Long toppingId);
}
