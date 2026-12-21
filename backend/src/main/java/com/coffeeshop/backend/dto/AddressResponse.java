package com.coffeeshop.backend.dto;

import com.coffeeshop.backend.entity.Address;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AddressResponse(
        Long id,
        String label,
        String customLabel,
        String receiverName,
        String receiverPhone,
        String street,
        String ward,
        String district,
        String province,
        String detail,
        BigDecimal latitude,
        BigDecimal longitude,
        Boolean isDefault,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static AddressResponse from(Address address) {
        return new AddressResponse(address.getId(), address.getLabel(), address.getCustomLabel(),
                address.getReceiverName(), address.getReceiverPhone(), address.getStreet(),
                address.getWard(), address.getDistrict(), address.getProvince(), address.getDetail(),
                address.getLatitude(), address.getLongitude(), address.getIsDefault(),
                address.getCreatedAt(), address.getUpdatedAt());
    }
}
