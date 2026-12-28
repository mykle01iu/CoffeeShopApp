package com.coffeeshop.backend.service;

import com.coffeeshop.backend.config.VietQrProperties;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Service
public class VietQrService {
    private final VietQrProperties properties;

    public VietQrService(VietQrProperties properties) {
        this.properties = properties;
    }

    public String imageUrl(String orderCode, BigDecimal amount) {
        if (properties.getBankId() == null || properties.getBankId().isBlank()
                || properties.getAccountNo() == null || properties.getAccountNo().isBlank()
                || amount == null || amount.signum() <= 0 || amount.stripTrailingZeros().scale() > 0) return null;
        String template = blank(properties.getTemplate()) ? "compact2" : properties.getTemplate().trim();
        String url = "https://img.vietqr.io/image/" + encode(properties.getBankId().trim())
                + "-" + encode(properties.getAccountNo().trim()) + "-" + encode(template) + ".png";
        StringBuilder query = new StringBuilder("?amount=")
                .append(amount.setScale(0, java.math.RoundingMode.UNNECESSARY).toPlainString())
                .append("&addInfo=").append(encode(orderCode == null ? "" : orderCode));
        if (!blank(properties.getAccountName())) {
            query.append("&accountName=").append(encode(properties.getAccountName().trim()));
        }
        return url + query;
    }

    private boolean blank(String value) { return value == null || value.isBlank(); }
    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
