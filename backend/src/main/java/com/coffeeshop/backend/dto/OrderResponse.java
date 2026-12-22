package com.coffeeshop.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

public record OrderResponse(
        Long id,
        Long userId,
        String customerName,
        String customerEmail,
        String status,
        BigDecimal totalAmount,
        OffsetDateTime createdAt,
        List<ItemResponse> items,
        String customerPhone,
        String orderCode,
        String fulfillment,
        String shipName,
        String shipPhone,
        String shipAddress,
        String shipNote,
        String note,
        String tableNo,
        Long storeId,
        String storeName,
        Long tableId,
        BigDecimal subtotal,
        BigDecimal shippingFee,
        BigDecimal discountAmount,
        BigDecimal tierDiscount,
        String paymentMethod,
        String paymentStatus,
        String cancelReason,
        Long beansEarned,
        OffsetDateTime updatedAt,
        Integer rating,
        String reviewText,
        OffsetDateTime reviewedAt,
        Long userVoucherId,
        String voucherCode,
        String voucherTitle,
        String voucherType,
        String vietQrUrl,
        OffsetDateTime paymentConfirmedAt,
        String paymentConfirmedBy,
        String paymentReference,
        String paymentNote
) {
    public OrderResponse(Long id, Long userId, String customerName, String customerEmail,
                         String status, BigDecimal totalAmount, OffsetDateTime createdAt,
                         List<ItemResponse> items, String customerPhone) {
        this(id, userId, customerName, customerEmail, status, totalAmount, createdAt, items,
                customerPhone, null, null, null, null, null, null, null, null, null, null, null, totalAmount,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, "CASH", "UNPAID", null,
                0L, createdAt, null, null, null, null, null, null, null, null, null, null, null, null);
    }

    public record ItemResponse(Long productId, String productName, BigDecimal unitPrice,
                               Integer quantity, BigDecimal lineTotal, String size,
                               Integer sugarLevel, String iceLevel, String temperature,
                               Boolean warmUp, BigDecimal toppingPrice, String note,
                               List<ToppingResponse> toppings) {
        public ItemResponse(Long productId, String productName, BigDecimal unitPrice,
                            Integer quantity, BigDecimal lineTotal) {
            this(productId, productName, unitPrice, quantity, lineTotal, null, null,
                    null, null, false, BigDecimal.ZERO, null, List.of());
        }
    }

    public record ToppingResponse(Long id, String name, BigDecimal unitPrice) { }
}
