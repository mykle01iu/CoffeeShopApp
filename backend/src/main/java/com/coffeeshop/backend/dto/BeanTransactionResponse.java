package com.coffeeshop.backend.dto;

import java.time.OffsetDateTime;

public record BeanTransactionResponse(Long id, Long orderId, Long amount, Long balanceBefore,
                                      Long balanceAfter, String type, String referenceId, String note,
                                      String performedBy, OffsetDateTime createdAt) { }
