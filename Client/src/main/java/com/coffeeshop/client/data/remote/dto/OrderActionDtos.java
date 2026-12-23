package com.coffeeshop.client.data.remote.dto;

import java.math.BigDecimal;

/** Các DTO cho preview đơn, huỷ đơn và đánh giá đơn. */
public final class OrderActionDtos {
    private OrderActionDtos() { }

    public static final class OrderPreviewResponseDto {
        public BigDecimal subtotal;
        public BigDecimal shippingFee;
        public BigDecimal discountAmount;
        public BigDecimal tierDiscount;
        public BigDecimal totalAmount;
        public String fulfillment;
        public String paymentMethod;
        public String paymentStatus;
        public Long userVoucherId;
        public String voucherCode;
        public String voucherTitle;
        public String voucherType;
    }

    public static final class CancelOrderRequestDto {
        public String reason;

        public CancelOrderRequestDto(String reason) {
            this.reason = reason;
        }
    }

    public static final class ReviewOrderRequestDto {
        public int rating;
        public String comment;

        public ReviewOrderRequestDto(int rating, String comment) {
            this.rating = rating;
            this.comment = comment;
        }
    }

    public static final class ReviewOrderResponseDto {
        public OrderResponseDto order;
        public Long beansAwarded;
    }
}
