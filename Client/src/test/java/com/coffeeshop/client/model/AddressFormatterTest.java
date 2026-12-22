package com.coffeeshop.client.model;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class AddressFormatterTest {

    @Test
    public void format_allFourParts_joinsWithCommaSpace() {
        assertEquals(
                "1 Đường Demo, Phường Hàng Trống, Quận Hoàn Kiếm, Hà Nội",
                AddressFormatter.format("1 Đường Demo", "Phường Hàng Trống", "Quận Hoàn Kiếm", "Hà Nội"));
    }

    @Test
    public void format_missingWard_skipsEmptyPartWithoutDoubleComma() {
        assertEquals(
                "1 Đường Demo, Quận Hoàn Kiếm, Hà Nội",
                AddressFormatter.format("1 Đường Demo", "", "Quận Hoàn Kiếm", "Hà Nội"));
        assertEquals(
                "1 Đường Demo, Quận Hoàn Kiếm, Hà Nội",
                AddressFormatter.format("1 Đường Demo", null, "Quận Hoàn Kiếm", "Hà Nội"));
    }

    @Test
    public void format_extraWhitespace_trimsEachPart() {
        assertEquals(
                "1 Đường Demo, Phường Hàng Trống, Hà Nội",
                AddressFormatter.format("  1 Đường Demo  ", " Phường Hàng Trống ", "   ", "  Hà Nội  "));
    }

    @Test
    public void format_trailingEmptyParts_noTrailingComma() {
        assertEquals(
                "1 Đường Demo",
                AddressFormatter.format("1 Đường Demo", "", null, "  "));
        assertEquals("", AddressFormatter.format(null));
        assertEquals("", AddressFormatter.format("", "  ", null, ""));
    }
}
