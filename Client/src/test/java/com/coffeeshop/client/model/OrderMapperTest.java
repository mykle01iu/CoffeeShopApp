package com.coffeeshop.client.model;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public final class OrderMapperTest {
    @Test
    public void mapsPendingAndPreparingToPreparing() {
        assertEquals(OrderStatus.PREPARING, OrderMapper.mapStatus("PENDING"));
        assertEquals(OrderStatus.PREPARING, OrderMapper.mapStatus("PREPARING"));
    }

    @Test
    public void mapsCompleted() {
        assertEquals(OrderStatus.COMPLETED, OrderMapper.mapStatus("COMPLETED"));
    }

    @Test
    public void mapsCancelled() {
        assertEquals(OrderStatus.CANCELLED, OrderMapper.mapStatus("CANCELLED"));
    }

    @Test
    public void mapsUnknownStatusToPreparing() {
        assertEquals(OrderStatus.PREPARING, OrderMapper.mapStatus("UNKNOWN"));
    }

    @Test
    public void formatsOrderIdWithSixDigits() {
        assertEquals("#000123", OrderMapper.formatOrderId(123));
    }

    @Test
    public void formatsCreatedAtWithDifferentFractionsAndTimezoneSuffix() {
        assertEquals("21:10 03/12/2026", OrderMapper.formatCreatedAt("2026-12-03T21:10:05.123"));
        assertEquals("21:10 03/12/2026", OrderMapper.formatCreatedAt("2026-12-03T21:10:05.123456"));
        assertEquals("21:10 03/12/2026", OrderMapper.formatCreatedAt("2026-12-03T21:10:05.123456789"));
        assertEquals("21:10 03/12/2026", OrderMapper.formatCreatedAt("2026-12-03T21:10:05"));
        assertEquals("21:10 03/12/2026", OrderMapper.formatCreatedAt("2026-12-03T21:10:05Z"));
    }

    @Test
    public void preservesInvalidCreatedAt() {
        assertEquals("not-a-date", OrderMapper.formatCreatedAt("not-a-date"));
    }
}
