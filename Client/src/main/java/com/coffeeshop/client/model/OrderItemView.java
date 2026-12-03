package com.coffeeshop.client.model;

public final class OrderItemView {
    public final String name;
    public final int quantity;
    public final int lineTotal;
    public final String optionText;
    public final int imageRes;
    public final int productId;
    public final SelectedOptions options;

    public OrderItemView(String name, int quantity, int lineTotal, String optionText, int imageRes,
                         int productId, SelectedOptions options) {
        this.name = name;
        this.quantity = quantity;
        this.lineTotal = lineTotal;
        this.optionText = optionText == null ? "" : optionText;
        this.imageRes = imageRes;
        this.productId = productId;
        this.options = options == null ? SelectedOptions.defaults() : options;
    }
}
