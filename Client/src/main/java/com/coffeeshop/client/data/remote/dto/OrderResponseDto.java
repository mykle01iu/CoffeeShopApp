package com.coffeeshop.client.data.remote.dto;

import java.math.BigDecimal;
import java.util.List;

/** Phản hồi đơn hàng từ backend. */
public final class OrderResponseDto {
    public Long id;
    public Long userId;
    public String orderCode;
    public String customerName;
    public String customerEmail;
    public String customerPhone;
    public String status;
    public String fulfillment;
    public String paymentMethod;
    public String paymentStatus;
    public String vietQrUrl;
    public BigDecimal subtotal;
    public BigDecimal shippingFee;
    public BigDecimal discountAmount;
    public BigDecimal tierDiscount;
    public BigDecimal totalAmount;
    public Long userVoucherId;
    public String voucherCode;
    public String voucherTitle;
    public String voucherType;
    public String shipName;
    public String shipPhone;
    public String shipAddress;
    public String receiverName;
    public String receiverPhone;
    public String addressSnapshot;
    public String storeName;
    public String tableNo;
    public String shipNote;
    public String note;
    public Long beansEarned;
    public Long beansAwarded;
    public Integer rating;
    public String reviewText;
    public String reviewedAt;
    public String cancelReason;
    public String createdAt;
    public List<Item> items;

    /** Sản phẩm trong phản hồi đơn hàng. */
    public static final class Item {
        public Long productId;
        public String productName;
        public BigDecimal unitPrice;
        public Integer quantity;
        public BigDecimal lineTotal;
        public String size;
        public Integer sugarLevel;
        public String iceLevel;
        public String temperature;
        public Boolean warmUp;
        public BigDecimal toppingPrice;
        public String note;
        public List<ToppingDto> toppings;
    }

    public static final class ToppingDto {
        public Long id;
        public String name;
        public BigDecimal unitPrice;
    }
}
