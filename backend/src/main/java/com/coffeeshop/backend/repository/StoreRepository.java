package com.coffeeshop.backend.repository;

import com.coffeeshop.backend.entity.Store;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface StoreRepository extends JpaRepository<Store, Long> {
    boolean existsByCodeIgnoreCase(String code);
    Optional<Store> findByCodeIgnoreCase(String code);
    List<Store> findAllByAvailableTrueOrderByNameAsc();
}
