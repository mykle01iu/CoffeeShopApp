package com.coffeeshop.backend.dto;

import java.math.BigDecimal;
import java.util.List;

public record OrderPreviewResponse(List<Item> items, BigDecimal subtotal, BigDecimal shippingFee,
                                   BigDecimal discountAmount, BigDecimal tierDiscount,
                                   BigDecimal totalAmount, String fulfillment,
                                   String paymentMethod, String paymentStatus,
                                   Long userVoucherId,String voucherCode,String voucherTitle,String voucherType) {
    public OrderPreviewResponse(List<Item> items,BigDecimal subtotal,BigDecimal shippingFee,BigDecimal discountAmount,
                                BigDecimal tierDiscount,BigDecimal totalAmount,String fulfillment,String paymentMethod,String paymentStatus) {
        this(items,subtotal,shippingFee,discountAmount,tierDiscount,totalAmount,fulfillment,paymentMethod,paymentStatus,null,null,null,null);
    }
    public record Item(Long productId, String productName, String size, BigDecimal unitPrice,
                       Integer quantity, List<Topping> toppings, Integer sugarLevel,
                       String iceLevel, String temperature, Boolean warmUp,
                       String note, BigDecimal lineTotal) { }
    public record Topping(Long id, String name, BigDecimal price) { }
}
