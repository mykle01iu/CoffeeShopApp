package com.coffeeshop.backend.service;

import com.coffeeshop.backend.config.VietQrProperties;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class VietQrServiceTest {
    @Test
    void buildsStaticVietQrImageUrl() {
        VietQrProperties properties = new VietQrProperties();
        properties.setBankId("970418");
        properties.setAccountNo("123456789");
        properties.setTemplate("compact2");
        properties.setAccountName("MO C MIEN");
        VietQrService service = new VietQrService(properties);

        String url = service.imageUrl("MM-TEST-001", new BigDecimal("99000"));

        assertNotNull(url);
        assertTrue(url.startsWith("https://img.vietqr.io/image/970418-123456789-compact2.png"));
        assertTrue(url.contains("amount=99000"));
        assertTrue(url.contains("addInfo=MM-TEST-001"));
        assertTrue(url.contains("accountName=MO%20C%20MIEN"));
    }

    @Test
    void returnsNullWhenAccountConfigurationIsMissing() {
        VietQrService service = new VietQrService(new VietQrProperties());
        assertNull(service.imageUrl("MM-TEST-001", new BigDecimal("1000")));
    }

    @Test
    void legacyFractionalTotalsDoNotBreakOrderReadsOrProduceRoundedQr() {
        VietQrProperties properties = new VietQrProperties();
        properties.setBankId("MB"); properties.setAccountNo("123456789");
        VietQrService service = new VietQrService(properties);
        assertNull(service.imageUrl("LEGACY", new BigDecimal("1000.50")));
        assertNull(service.imageUrl("LEGACY", BigDecimal.ZERO));
    }
}
