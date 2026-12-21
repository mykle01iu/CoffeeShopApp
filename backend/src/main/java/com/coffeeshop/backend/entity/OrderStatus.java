package com.coffeeshop.backend.entity;

import java.util.Locale;

public enum OrderStatus {
    PENDING, CONFIRMED, PREPARING, DELIVERING, READY, COMPLETED, CANCELLED;

    /** Preserves the original transition API for callers and legacy-order tests. */
    public boolean canTransitionTo(OrderStatus next) {
        if (next == null || next == this || this == COMPLETED || this == CANCELLED) return false;
        return switch (this) {
            case PENDING -> next == PREPARING || next == CANCELLED;
            case PREPARING -> next == COMPLETED || next == CANCELLED;
            default -> next == CANCELLED;
        };
    }

    public boolean canTransitionTo(OrderStatus next, String fulfillment) {
        if (next == null || next == this || this == COMPLETED || this == CANCELLED) return false;
        if (next == CANCELLED) return true;
        if (fulfillment == null || fulfillment.isBlank()) {
            // Do not guess fulfillment for historical orders with no snapshot.
            return this == PENDING && next == PREPARING || this == PREPARING && next == COMPLETED;
        }
        String route = fulfillment.trim().toUpperCase(Locale.ROOT);
        return switch (this) {
            case PENDING -> next == CONFIRMED;
            case CONFIRMED -> next == PREPARING;
            case PREPARING -> "DELIVERY".equals(route) ? next == DELIVERING : next == READY;
            case DELIVERING -> "DELIVERY".equals(route) && next == COMPLETED;
            case READY -> !"DELIVERY".equals(route) && next == COMPLETED;
            case COMPLETED, CANCELLED -> false;
        };
    }
}
