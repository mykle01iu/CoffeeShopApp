package com.coffeeshop.client.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Định dạng chuỗi địa chỉ giao hàng từ các phần khác rỗng, nối bằng ", ". */
public final class AddressFormatter {

    private AddressFormatter() {
    }

    @NonNull
    public static String format(@Nullable Address address) {
        if (address == null) {
            return "";
        }
        return format(address.street, address.ward, address.district, address.city);
    }

    @NonNull
    public static String format(@Nullable String street,
                                @Nullable String ward,
                                @Nullable String district,
                                @Nullable String city) {
        List<String> parts = new ArrayList<>(4);
        addIfNotEmpty(parts, street);
        addIfNotEmpty(parts, ward);
        addIfNotEmpty(parts, district);
        addIfNotEmpty(parts, city);
        if (parts.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(parts.get(i));
        }
        return sb.toString();
    }

    private static void addIfNotEmpty(@NonNull List<String> parts, @Nullable String value) {
        if (value == null) {
            return;
        }
        String trimmed = value.trim();
        if (!trimmed.isEmpty()) {
            parts.add(trimmed);
        }
    }
}
