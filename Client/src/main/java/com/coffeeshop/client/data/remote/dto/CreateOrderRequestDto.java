package com.coffeeshop.client.data.remote.dto;

import java.util.List;

/** Yêu cầu tạo đơn hoặc xem trước giá cho POST /api/orders và POST /api/orders/preview. */
public final class CreateOrderRequestDto {
    public List<Item> items;
    public String fulfillment;
    public Long addressId;
    public Long storeId;
    public Long tableId;
    public String tableCode;
    public String tableNo;
    public String shipNote;
    public String paymentMethod;
    public String note;
    public Long userVoucherId;

    public CreateOrderRequestDto(List<Item> items) {
        this.items = items;
    }

    /** Sản phẩm, số lượng và tuỳ chọn pha chế trong yêu cầu tạo đơn. */
    public static final class Item {
        public Long productId;
        public Integer quantity;
        public String size;
        public List<Long> toppingIds;
        public Integer sugarLevel;
        public String iceLevel;
        public String temperature;
        public Boolean warmUp;
        public String note;

        public Item(Long productId, Integer quantity) {
            this.productId = productId;
            this.quantity = quantity;
        }
    }
}
