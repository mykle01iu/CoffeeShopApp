package com.coffeeshop.backend.repository;

import com.coffeeshop.backend.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByCategory(String category);

    List<Product> findByAvailableTrue();
    long countByAvailableTrue();
    long countByAvailableFalse();

    @Query("SELECT p FROM Product p WHERE "
            + "(:search IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :search, '%'))) AND "
            + "(:category IS NULL OR UPPER(p.category) = UPPER(:category)) AND "
            + "(:available IS NULL OR p.available = :available)")
    Page<Product> searchProducts(@Param("search") String search,
                                 @Param("category") String category,
                                 @Param("available") Boolean available,
                                 Pageable pageable);
}
