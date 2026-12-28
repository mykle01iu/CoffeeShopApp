package com.coffeeshop.backend.exception;

import com.coffeeshop.backend.dto.OrderPreviewResponse;

public class OrderQuoteException extends RuntimeException {
    private final String code;
    private final OrderPreviewResponse quote;

    public OrderQuoteException(String code, String message, OrderPreviewResponse quote) {
        super(message);
        this.code = code;
        this.quote = quote;
    }

    public String getCode() { return code; }
    public OrderPreviewResponse getQuote() { return quote; }
}
