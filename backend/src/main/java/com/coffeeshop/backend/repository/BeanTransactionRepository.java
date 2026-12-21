package com.coffeeshop.backend.repository;

import com.coffeeshop.backend.entity.BeanTransaction;
import com.coffeeshop.backend.entity.BeanTransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;

public interface BeanTransactionRepository extends JpaRepository<BeanTransaction, Long> {
    @EntityGraph(attributePaths = {"user", "order"})
    Page<BeanTransaction> findByUser_IdOrderByCreatedAtDescIdDesc(Long userId, Pageable pageable);
    Optional<BeanTransaction> findByUser_IdAndIdempotencyKey(Long userId, String idempotencyKey);
    Optional<BeanTransaction> findByOrder_IdAndType(Long orderId, BeanTransactionType type);
    @Query("select coalesce(sum(t.amount),0) from BeanTransaction t where t.type=:type")
    long sumByType(@org.springframework.data.repository.query.Param("type") BeanTransactionType type);
}
