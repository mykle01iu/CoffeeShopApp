package com.coffeeshop.backend.repository;

import com.coffeeshop.backend.entity.ProductSize;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductSizeRepository extends JpaRepository<ProductSize, Long> {
    List<ProductSize> findByProductId(Long productId);
    boolean existsByProductIdAndSizeIgnoreCase(Long productId, String size);
    boolean existsByProductIdAndSizeIgnoreCaseAndIdNot(Long productId, String size, Long id);
    java.util.Optional<ProductSize> findByProductIdAndSizeIgnoreCase(Long productId, String size);
}
