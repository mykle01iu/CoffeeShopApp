package com.coffeeshop.client.data.remote.dto;

/** DTO cửa hàng, bàn và QR tại quán (Phase 4). */
public final class StoreTableDtos {
    private StoreTableDtos() { }

    public static final class StoreDto {
        public Long id;
        public String name;
        public String address;
        public String phone;
        public Boolean available;
    }

    public static final class CafeTableDto {
        public Long id;
        public Long storeId;
        public String tableNumber;
        public String tableName;
        public Integer capacity;
        public String serviceStatus;
    }

    public static final class TableResolveDto {
        public Long tableId;
        public Long storeId;
        public String storeName;
        public String tableNumber;
        public String tableName;
        public Integer capacity;
        public String serviceStatus;
    }
}
