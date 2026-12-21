package com.coffeeshop.backend.repository;

import com.coffeeshop.backend.entity.VoucherAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface VoucherAuditRepository extends JpaRepository<VoucherAuditLog,Long> { List<VoucherAuditLog> findByVoucher_IdOrderByCreatedAtDesc(Long voucherId); }
