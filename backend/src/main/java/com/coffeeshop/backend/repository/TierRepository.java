package com.coffeeshop.backend.repository;

import com.coffeeshop.backend.entity.Tier;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TierRepository extends JpaRepository<Tier, Long> {
    Optional<Tier> findByCodeIgnoreCase(String code);
    List<Tier> findAllByAvailableTrueOrderBySortOrderAsc();
    List<Tier> findAllByOrderBySortOrderAsc();
}
