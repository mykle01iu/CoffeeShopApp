package com.coffeeshop.backend.dto;

public record OrderQuoteErrorResponse(String timestamp, int status, String error, String message,
                                      String path, String code, OrderPreviewResponse quote) { }
