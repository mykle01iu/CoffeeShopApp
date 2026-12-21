package com.coffeeshop.backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public record CreateOrderRequest(
        @NotEmpty @Size(max = 50) List<@NotNull @Valid Item> items,
        String fulfillment,
        Long addressId,
        @Size(max = 1000) String shipNote,
        Long storeId,
        @Size(max = 30) String tableNo,
        String paymentMethod,
        @Size(max = 1000) String note,
        Long tableId,
        @Size(max = 100) String tableCode,
        @Positive Long userVoucherId
) {
    public CreateOrderRequest(List<Item> items) { this(items,null,null,null,null,null,null,null,null,null,null); }
    public CreateOrderRequest(List<Item> items,String fulfillment,Long addressId,String shipNote,Long storeId,String tableNo,String paymentMethod,String note) {
        this(items,fulfillment,addressId,shipNote,storeId,tableNo,paymentMethod,note,null,null,null);
    }
    public CreateOrderRequest(List<Item> items,String fulfillment,Long addressId,String shipNote,Long storeId,String tableNo,String paymentMethod,String note,Long tableId,String tableCode) {
        this(items,fulfillment,addressId,shipNote,storeId,tableNo,paymentMethod,note,tableId,tableCode,null);
    }
    public boolean hasExtendedOptions() {
        return fulfillment != null || addressId != null || shipNote != null || storeId != null || tableNo != null
                || paymentMethod != null || note != null || tableId != null || tableCode != null || userVoucherId != null
                || items.stream().anyMatch(item -> item != null && item.hasCustomization());
    }
    public record Item(@NotNull @Positive Long productId,@NotNull @Min(1) @Max(100) Integer quantity,
                       String size,List<@NotNull @Positive Long> toppingIds,@Min(0) @Max(100) Integer sugarLevel,
                       String iceLevel,String temperature,Boolean warmUp,@Size(max = 1000) String note) {
        public Item(Long productId,Integer quantity) { this(productId,quantity,null,null,null,null,null,null,null); }
        public boolean hasCustomization() { return size != null || (toppingIds != null && !toppingIds.isEmpty()) || sugarLevel != null || iceLevel != null || temperature != null || warmUp != null || note != null; }
    }
}
