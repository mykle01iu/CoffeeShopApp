package com.coffeeshop.client.model;

import java.util.ArrayList;
import java.util.List;

public final class OrderExtras {
    public String receiverName, phone, address, paymentMethod, note, voucherCode;
    public int itemsSubtotal, shippingFee, discount;
    public List<Line> lines = new ArrayList<>();
    public static final class Line {
        public int productId, quantity;
        public String size, sugar, ice, note;
        public List<String> toppingIds = new ArrayList<>();
        public boolean warmUp;
    }
}
