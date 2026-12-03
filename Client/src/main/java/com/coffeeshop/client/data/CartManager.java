package com.coffeeshop.client.data;

import android.content.Context;
/** Home badge facade over the same repository used by CartActivity and CheckoutActivity. */
public final class CartManager {
    private CartManager() { }

    public static int getTotalItemCount(Context context) {
        return CartRepository.totalQuantity(context);
    }

    /** Xoá giỏ hàng của người dùng hiện tại. */
    public static void clearCart(Context context) {
        CartRepository.clear(context);
    }
}
