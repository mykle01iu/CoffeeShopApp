package com.coffeeshop.client.ui.auth;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public final class BirthdayWheelTest {
    @Test
    public void daysInMonth_handlesLeapYearsCorrectly() {
        assertEquals(29, BirthdayWheelSheet.daysInMonth(2000, 2));
        assertEquals(28, BirthdayWheelSheet.daysInMonth(1900, 2));
        assertEquals(29, BirthdayWheelSheet.daysInMonth(2024, 2));
        assertEquals(28, BirthdayWheelSheet.daysInMonth(2023, 2));
    }

    @Test
    public void daysInMonth_handles30And31DayMonths() {
        assertEquals(31, BirthdayWheelSheet.daysInMonth(2024, 1));
        assertEquals(30, BirthdayWheelSheet.daysInMonth(2024, 4));
        assertEquals(30, BirthdayWheelSheet.daysInMonth(2024, 6));
        assertEquals(31, BirthdayWheelSheet.daysInMonth(2024, 7));
        assertEquals(30, BirthdayWheelSheet.daysInMonth(2024, 9));
        assertEquals(30, BirthdayWheelSheet.daysInMonth(2024, 11));
        assertEquals(31, BirthdayWheelSheet.daysInMonth(2024, 12));
    }
}
