package com.coffeeshop.backend.repository;

import com.coffeeshop.backend.entity.SecurityAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SecurityAuditLogRepository extends JpaRepository<SecurityAuditLog, Long> {}
