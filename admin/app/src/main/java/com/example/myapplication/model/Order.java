package com.example.myapplication.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Order data used by the admin order list and detail screens. */
public class Order {
    public static class Item {
        public final String name;
        public final int quantity;
        public final int unitPrice;
        public final int lineTotal;
        public final String size, iceLevel, temperature, note;
        public final int sugarLevel;
        public final boolean warmUp;
        public final List<String> toppings;

        public Item(String name, int quantity, int unitPrice) {
            this(name, quantity, unitPrice, quantity * unitPrice, "", 0, "", "", false, "", Collections.emptyList());
        }

        public Item(String name, int quantity, int unitPrice, int lineTotal, String size,
                    int sugarLevel, String iceLevel, String temperature, boolean warmUp,
                    String note, List<String> toppings) {
            this.name = name == null ? "Sản phẩm" : name;
            this.quantity = quantity;
            this.unitPrice = unitPrice;
            this.lineTotal = lineTotal;
            this.size = size == null ? "" : size;
            this.sugarLevel = sugarLevel;
            this.iceLevel = iceLevel == null ? "" : iceLevel;
            this.temperature = temperature == null ? "" : temperature;
            this.warmUp = warmUp;
            this.note = note == null ? "" : note;
            this.toppings = toppings == null ? Collections.emptyList() : toppings;
        }
    }

    public final String id, customer, customerEmail, phone, dateTime, status, fulfillment;
    public final String address, payment, note, orderCode, shipName, shipPhone, shipAddress;
    public final String shipNote, storeName, paymentStatus, paymentReference, paymentNote, cancelReason;
    public final String tableNo, updatedAt, paymentConfirmedAt, paymentConfirmedBy, rawStatus;
    public final int deliveryFee, totalAmount, subtotal, shippingFee, discountAmount, tierDiscount;
    public final long backendId;
    public final List<Item> items;

    public Order(String id, String customer, String phone, String dateTime, String status,
                 String fulfillment, String address, String payment, String note,
                 int deliveryFee, Item... items) {
        this(parseId(id), id, customer, "", phone, dateTime, status, fulfillment, address,
                payment, note, -1, deliveryFee, 0, 0, -1, "", "", "", "", "", "", "",
                "", "", "", "", "", "", items);
    }

    public Order(String id, String customer, String customerEmail, String dateTime,
                 String status, int totalAmount, Item... items) {
        this(parseId(id), id, customer, customerEmail, "", dateTime, status, "", "", "", "",
                -1, 0, 0, 0, totalAmount, "", "", "", "", "", "", "", "", "", "", "", "", "", items);
    }

    public Order(String id, String customer, String customerEmail, String phone,
                 String dateTime, String status, int totalAmount, Item... items) {
        this(parseId(id), id, customer, customerEmail, phone, dateTime, status, "", "", "", "",
                -1, 0, 0, 0, totalAmount, "", "", "", "", "", "", "", "", "", "", "", "", "", items);
    }

    public Order(String id, String customer, String customerEmail, String phone,
                 String dateTime, String status, String fulfillment, int totalAmount, Item... items) {
        this(parseId(id), id, customer, customerEmail, phone, dateTime, status, fulfillment, "", "", "",
                -1, 0, 0, 0, totalAmount, "", "", "", "", "", "", "", "", "", "", "", "", "", items);
    }

    public Order(long backendId, String id, String customer, String customerEmail, String phone,
                 String dateTime, String status, String fulfillment, String address,
                 String paymentMethod, String customerNote, int subtotal, int shippingFee,
                 int discountAmount, int tierDiscount, int totalAmount, String orderCode,
                 String shipName, String shipPhone, String shipNote, String storeName,
                 String tableNo, String paymentStatus, String paymentReference, String paymentNote,
                 String cancelReason, String updatedAt, String paymentConfirmedAt,
                 String paymentConfirmedBy, Item... items) {
        this.backendId = backendId;
        this.id = safe(id);
        this.customer = safe(customer);
        this.customerEmail = safe(customerEmail);
        this.phone = safe(phone);
        this.dateTime = safe(dateTime);
        this.status = safe(status);
        this.rawStatus = statusCode(status);
        this.fulfillment = safe(fulfillment);
        this.address = safe(address);
        this.payment = safe(paymentMethod);
        this.note = safe(customerNote);
        this.deliveryFee = shippingFee;
        this.totalAmount = totalAmount;
        this.subtotal = subtotal;
        this.shippingFee = shippingFee;
        this.discountAmount = discountAmount;
        this.tierDiscount = tierDiscount;
        this.orderCode = safe(orderCode);
        this.shipName = safe(shipName);
        this.shipPhone = safe(shipPhone);
        this.shipAddress = safe(address);
        this.shipNote = safe(shipNote);
        this.storeName = safe(storeName);
        this.tableNo = safe(tableNo);
        this.paymentStatus = safe(paymentStatus);
        this.paymentReference = safe(paymentReference);
        this.paymentNote = safe(paymentNote);
        this.cancelReason = safe(cancelReason);
        this.updatedAt = safe(updatedAt);
        this.paymentConfirmedAt = safe(paymentConfirmedAt);
        this.paymentConfirmedBy = safe(paymentConfirmedBy);
        this.items = new ArrayList<>();
        if (items != null) Collections.addAll(this.items, items);
    }

    public int getSubtotal() {
        if (subtotal >= 0) return subtotal;
        int total = 0;
        for (Item item : items) total += item.lineTotal;
        return total;
    }

    public int getTotal() { return totalAmount >= 0 ? totalAmount : getSubtotal() + deliveryFee; }

    /** Public order code matching the customer app, based on the backend numeric ID. */
    public String getDisplayCode() {
        return "#" + String.format(Locale.ROOT, "%06d", backendId);
    }

    public String getItemSummary() {
        if (items.isEmpty()) return "Chưa có món";
        int count = 0;
        for (Item item : items) count += item.quantity;
        return count + " món · " + items.get(0).name
                + (items.size() > 1 ? " và " + (items.size() - 1) + " món khác" : "");
    }

    public static long parseId(String id) {
        if (id == null) return 0;
        String digits = id.replaceAll("[^0-9]", "");
        try { return digits.isEmpty() ? 0 : Long.parseLong(digits); }
        catch (NumberFormatException ignored) { return 0; }
    }

    private static String statusCode(String value) {
        if (value == null) return "";
        switch (value) {
            case "Chờ xác nhận": return "PENDING";
            case "Đã xác nhận": return "CONFIRMED";
            case "Đang chuẩn bị": return "PREPARING";
            case "Đang giao": return "DELIVERING";
            case "Sẵn sàng nhận": return "READY";
            case "Hoàn thành": return "COMPLETED";
            case "Đã hủy": return "CANCELLED";
            default: return value;
        }
    }

    private static String safe(String value) { return value == null ? "" : value; }
}
