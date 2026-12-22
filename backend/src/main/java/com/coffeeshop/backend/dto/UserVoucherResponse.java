package com.coffeeshop.backend.dto;

import com.coffeeshop.backend.entity.UserVoucherStatus;
import com.coffeeshop.backend.entity.VoucherSource;
import com.coffeeshop.backend.entity.VoucherType;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record UserVoucherResponse(Long userVoucherId, Long voucherId, String code, String title,
        String description, String imageUrl, VoucherType type, BigDecimal value, BigDecimal maxDiscount,
        BigDecimal minOrder, Long beanCost, String tierRequired, LocalDateTime startAt,
        LocalDateTime expiresAt, UserVoucherStatus status, VoucherSource source,
        Long usedOrderId, boolean eligible, String ineligibleReason, LocalDateTime claimedAt,
        LocalDateTime usedAt) { }
