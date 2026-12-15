package com.coffeeshop.client.model;

/** Client-side payable amount using backend item total and locally stored delivery adjustments. */
public final class OrderTotals {
    private OrderTotals() { }

    public static Result payable(int backendTotal, int shippingFee, int discount) {
        long value = (long) backendTotal + shippingFee - discount;
        return new Result((int) Math.max(0L, Math.min(Integer.MAX_VALUE, value)), true);
    }

    public static Result payable(int backendTotal, Integer shippingFee, Integer discount) {
        if (shippingFee == null || discount == null) return new Result(Math.max(0, backendTotal), false);
        return payable(backendTotal, shippingFee.intValue(), discount.intValue());
    }

    public static final class Result {
        public final int amount;
        public final boolean hasLocalAdjustments;
        private Result(int amount, boolean hasLocalAdjustments) {
            this.amount = amount;
            this.hasLocalAdjustments = hasLocalAdjustments;
        }
    }
}
