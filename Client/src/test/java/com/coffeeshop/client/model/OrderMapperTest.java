package com.coffeeshop.client.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import com.coffeeshop.client.data.remote.dto.OrderResponseDto;
import java.math.BigDecimal;

public final class OrderMapperTest {
    @Test
    public void mapsPendingAndPreparing() {
        assertEquals(OrderStatus.PENDING, OrderMapper.mapStatus("PENDING"));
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
    public void mapsUnknownStatusToPending() {
        assertEquals(OrderStatus.PENDING, OrderMapper.mapStatus("UNKNOWN"));
        assertEquals(OrderStatus.PENDING, OrderMapper.mapStatus(null));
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

    @Test
    public void mapsResponseWithFallbackProductAndNullTotal() {
        OrderResponseDto dto = new OrderResponseDto();
        dto.id = 123L;
        dto.totalAmount = null;
        dto.status = null;
        dto.createdAt = "2026-12-03T21:05:09.123456";
        OrderResponseDto.Item item = new OrderResponseDto.Item();
        item.productId = 77L;
        item.productName = "Trà sữa thật";
        item.unitPrice = new BigDecimal("35000");
        item.quantity = 2;
        dto.items = java.util.Collections.singletonList(item);
        Order order = OrderMapper.toOrder(dto, null, 1);
        assertEquals("#000123", order.id);
        assertEquals(0, order.total);
        assertEquals(OrderStatus.PENDING, order.status);
        assertEquals("21:05 03/12/2026", order.createdAt);
        assertEquals("Trà sữa thật", order.items.get(0).product.name);
        assertEquals(35000, order.items.get(0).product.price);
    }

    @Test
    public void usesBackendLineTotalAndMapsSingleExtrasLine() {
        OrderResponseDto dto = sampleDto();
        dto.items.get(0).lineTotal = null;
        OrderExtras extras = new OrderExtras();
        OrderExtras.Line line = new OrderExtras.Line();
        line.productId = 77; line.quantity = 2; line.size = "M"; line.sugar = "FIFTY"; line.ice = "LESS"; line.note = "ít ngọt";
        extras.lines.add(line);
        Order order = OrderMapper.toOrder(dto, null, extras, 1);
        assertEquals(70000, order.itemViews.get(0).lineTotal);
        assertTrue(order.itemViews.get(0).optionText.contains("Size M"));
        assertTrue(order.itemViews.get(0).optionText.contains("Ghi chú: ít ngọt"));
        assertEquals(Size.M, order.itemViews.get(0).options.size);
    }

    @Test
    public void mapsMultipleExtrasLinesAsCombinedOptionText() {
        OrderResponseDto dto = sampleDto();
        OrderExtras extras = new OrderExtras();
        OrderExtras.Line first = new OrderExtras.Line(); first.productId=77; first.quantity=2; first.size="M"; first.sugar="FIFTY"; first.ice="NORMAL";
        OrderExtras.Line second = new OrderExtras.Line(); second.productId=77; second.quantity=1; second.size="L"; second.sugar="HUNDRED"; second.ice="LESS";
        extras.lines.add(first); extras.lines.add(second);
        OrderItemView view = OrderMapper.toOrder(dto, null, extras, 1).itemViews.get(0);
        assertEquals(Size.S, view.options.size);
        assertTrue(view.optionText.contains("2 ly: Size M"));
        assertTrue(view.optionText.contains("1 ly: Size L"));
        assertTrue(view.optionText.contains(" | "));
    }

    @Test
    public void missingExtrasProducesEmptyOptionText() {
        OrderItemView view = OrderMapper.toOrder(sampleDto(), null, (OrderExtras) null, 1).itemViews.get(0);
        assertEquals("", view.optionText);
    }

    private OrderResponseDto sampleDto() {
        OrderResponseDto dto = new OrderResponseDto(); dto.id=123L; dto.status="PENDING";
        OrderResponseDto.Item item = new OrderResponseDto.Item(); item.productId=77L; item.productName="Trà";
        item.unitPrice=new BigDecimal("35000"); item.quantity=2; item.lineTotal=new BigDecimal("70000");
        dto.items=java.util.Collections.singletonList(item);
        return dto;
    }
}
