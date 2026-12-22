package com.coffeeshop.backend.repository;

import com.coffeeshop.backend.entity.TierHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TierHistoryRepository extends JpaRepository<TierHistory, Long> {
    List<TierHistory> findByUser_IdOrderByChangedAtAscIdAsc(Long userId);
}
