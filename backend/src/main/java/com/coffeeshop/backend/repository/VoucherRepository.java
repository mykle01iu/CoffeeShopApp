package com.coffeeshop.backend.repository;

import com.coffeeshop.backend.entity.Voucher;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.Optional;

public interface VoucherRepository extends JpaRepository<Voucher,Long> {
    Optional<Voucher> findByCodeIgnoreCase(String code);
    boolean existsById(Long id);
    @Query("select v from Voucher v where (:available is null or v.available=:available) and (:search is null or upper(v.code) like concat('%',:search,'%') or upper(v.title) like concat('%',:search,'%'))")
    Page<Voucher> search(@Param("search") String search,@Param("available") Boolean available,Pageable pageable);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select v from Voucher v where v.id=:id") Optional<Voucher> findByIdForUpdate(@Param("id") Long id);
}
