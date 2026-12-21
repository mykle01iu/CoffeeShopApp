package com.coffeeshop.backend.service;

import com.coffeeshop.backend.entity.SecurityAuditLog;
import com.coffeeshop.backend.repository.SecurityAuditLogRepository;
import org.springframework.stereotype.Service;

@Service
public class SecurityAuditService {
    private final SecurityAuditLogRepository logs;

    public SecurityAuditService(SecurityAuditLogRepository logs) {
        this.logs = logs;
    }

    public void record(Long userId, String event, String detail) {
        if (detail != null && detail.length() > 500) detail = detail.substring(0, 500);
        logs.save(new SecurityAuditLog(userId, event, detail));
    }
}
