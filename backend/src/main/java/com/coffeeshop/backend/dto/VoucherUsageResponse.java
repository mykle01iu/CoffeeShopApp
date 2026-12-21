package com.coffeeshop.backend.dto;

import com.coffeeshop.backend.entity.VoucherUsageStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
public record VoucherUsageResponse(Long id,Long userVoucherId,String memberCode,String orderCode,
        BigDecimal discountAmount,VoucherUsageStatus status,LocalDateTime usedAt,LocalDateTime restoredAt) { }
