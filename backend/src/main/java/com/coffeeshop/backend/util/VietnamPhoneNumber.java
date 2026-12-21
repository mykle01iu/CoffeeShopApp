package com.coffeeshop.backend.util;

import java.util.regex.Pattern;

/** Normalizes Vietnamese numbers to the domestic 0xxxxxxxxx representation. */
public final class VietnamPhoneNumber {
    private static final Pattern DOMESTIC = Pattern.compile("0\\d{9}");
    private static final Pattern INTERNATIONAL = Pattern.compile("\\+84\\d{9}");

    private VietnamPhoneNumber() { }

    public static String normalize(String input) {
        if (input == null || input.isBlank()) return null;
        String value = input.trim().replaceAll("[\\s().-]", "");
        if (DOMESTIC.matcher(value).matches()) return value;
        if (INTERNATIONAL.matcher(value).matches()) return "0" + value.substring(3);
        throw new IllegalArgumentException("So dien thoai Viet Nam khong hop le");
    }

    public static boolean isValid(String input) {
        try {
            normalize(input);
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
