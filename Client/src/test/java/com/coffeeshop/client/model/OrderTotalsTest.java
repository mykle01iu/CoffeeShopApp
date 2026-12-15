package com.coffeeshop.client.model;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class OrderTotalsTest {
    @Test public void addsLocalShippingAndDiscount() {
        OrderTotals.Result result = OrderTotals.payable(29000, 15000, 0);
        assertEquals(44000, result.amount);
        assertTrue(result.hasLocalAdjustments);
    }

    @Test public void missingLocalAdjustmentsKeepsBackendAmountAndMarksUnavailable() {
        OrderTotals.Result result = OrderTotals.payable(29000, (Integer) null, null);
        assertEquals(29000, result.amount);
        assertFalse(result.hasLocalAdjustments);
    }

    @Test public void discountCannotMakePayableNegative() {
        assertEquals(0, OrderTotals.payable(1000, 0, 2000).amount);
    }

    @Test public void zeroShippingIsSupported() {
        assertEquals(29000, OrderTotals.payable(29000, 0, 0).amount);
        assertTrue(OrderTotals.payable(29000, 0, 0).hasLocalAdjustments);
    }
}
