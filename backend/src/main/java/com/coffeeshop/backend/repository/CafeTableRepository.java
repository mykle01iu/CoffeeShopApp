package com.coffeeshop.backend.repository;

import com.coffeeshop.backend.entity.CafeTable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface CafeTableRepository extends JpaRepository<CafeTable, Long> {
    @EntityGraph(attributePaths = "store")
    List<CafeTable> findAllByStore_IdOrderByTableNumberAsc(Long storeId);
    @EntityGraph(attributePaths = "store")
    Optional<CafeTable> findByQrCode(String qrCode);
    boolean existsByStore_IdAndTableNumberIgnoreCase(Long storeId, String tableNumber);
    long countByServiceStatus(String serviceStatus);
    long countByAvailableTrue();
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = "store")
    @Query("SELECT t FROM CafeTable t WHERE t.id = :id")
    Optional<CafeTable> findByIdForUpdate(@Param("id") Long id);
}
