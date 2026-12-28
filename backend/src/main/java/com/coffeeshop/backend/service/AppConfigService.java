package com.coffeeshop.backend.service;

import com.coffeeshop.backend.entity.AppConfig;
import com.coffeeshop.backend.repository.AppConfigRepository;
import org.springframework.beans.BeanUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class AppConfigService {
    private final AppConfigRepository configs;

    public AppConfigService(AppConfigRepository configs) {
        this.configs = configs;
    }

    @Transactional(readOnly = true)
    public AppConfig getEffective() {
        // Return a detached copy: resolving legacy nulls must never write during a GET/quote.
        AppConfig effective = new AppConfig();
        configs.findById(1).ifPresent(stored -> BeanUtils.copyProperties(stored, effective));
        normalize(effective, HttpStatus.CONFLICT);
        return effective;
    }

    @Transactional
    public AppConfig update(AppConfig request) {
        request.setId(1);
        normalize(request, HttpStatus.BAD_REQUEST);
        return configs.saveAndFlush(request);
    }

    private void normalize(AppConfig config, HttpStatus errorStatus) {
        config.setShippingFee(amount(config.getShippingFee(), AppConfig.DEFAULT_SHIPPING_FEE, errorStatus));
        config.setFreeShippingThreshold(amount(config.getFreeShippingThreshold(),
                AppConfig.DEFAULT_FREE_SHIPPING_THRESHOLD, errorStatus));
    }

    private BigDecimal amount(BigDecimal value, BigDecimal fallback, HttpStatus errorStatus) {
        if (value == null) return fallback;
        if (value.signum() < 0 || value.compareTo(new BigDecimal("9999999999999.99")) > 0) {
            throw new ResponseStatusException(errorStatus, "Shipping configuration must be non-negative and fit decimal(15,2)");
        }
        try {
            return value.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException ex) {
            throw new ResponseStatusException(errorStatus, "Shipping configuration allows at most two decimal places");
        }
    }
}
