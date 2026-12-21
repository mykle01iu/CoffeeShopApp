package com.coffeeshop.backend.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class VietnamPhoneNumberTest {
    @Test void normalizesDomesticNumber() {
        assertEquals("0912345678", VietnamPhoneNumber.normalize("0912345678"));
    }

    @Test void normalizesInternationalNumber() {
        assertEquals("0912345678", VietnamPhoneNumber.normalize("+84912345678"));
    }

    @Test void rejectsInvalidNumbers() {
        assertFalse(VietnamPhoneNumber.isValid("091234567"));
        assertThrows(IllegalArgumentException.class,
                () -> VietnamPhoneNumber.normalize("+840912345678"));
    }
}
