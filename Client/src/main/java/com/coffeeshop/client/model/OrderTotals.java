package com.coffeeshop.client.model;

/** Client-side payable amount using locally stored item subtotal and delivery adjustments when available. */
public final class OrderTotals {
    private OrderTotals() { }

    public static Result payable(int backendTotal, int shippingFee, int discount) {
        return calculate(backendTotal, shippingFee, discount, true);
    }

    public static Result payable(int backendTotal, int itemsSubtotal, int shippingFee, int discount) {
        boolean hasItemsSubtotal = itemsSubtotal > 0;
        return calculate(hasItemsSubtotal ? itemsSubtotal : backendTotal, shippingFee, discount, true);
    }

    public static Result payable(int backendTotal, Integer shippingFee, Integer discount) {
        if (shippingFee == null || discount == null) {
            int itemsSubtotal = Math.max(0, backendTotal);
            return new Result(itemsSubtotal, itemsSubtotal, false);
        }
        return payable(backendTotal, shippingFee.intValue(), discount.intValue());
    }

    private static Result calculate(int itemsSubtotal, int shippingFee, int discount,
                                    boolean hasLocalAdjustments) {
        long value = (long) itemsSubtotal + shippingFee - discount;
        return new Result(itemsSubtotal,
                (int) Math.max(0L, Math.min(Integer.MAX_VALUE, value)), hasLocalAdjustments);
    }

    public static final class Result {
        public final int itemsSubtotal;
        public final int amount;
        public final boolean hasLocalAdjustments;
        private Result(int itemsSubtotal, int amount, boolean hasLocalAdjustments) {
            this.itemsSubtotal = itemsSubtotal;
            this.amount = amount;
            this.hasLocalAdjustments = hasLocalAdjustments;
        }
    }
}
