package com.coffeeshop.client.data.remote.dto;

/** DTO địa chỉ giao hàng cho /api/me/addresses. */
public final class AddressDto {
    public Long id;
    public String label;
    public String customLabel;
    public String receiverName;
    public String receiverPhone;
    public String street;
    public String ward;
    public String district;
    public String province;
    public String detail;
    public Double latitude;
    public Double longitude;
    public Boolean isDefault;
}
