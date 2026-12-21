package com.coffeeshop.backend.dto;

import java.time.LocalDateTime;

public record BeanTransactionResponse(Long id, Long orderId, Long amount, Long balanceBefore,
                                      Long balanceAfter, String type, String referenceId, String note,
                                      String performedBy, LocalDateTime createdAt) { }
