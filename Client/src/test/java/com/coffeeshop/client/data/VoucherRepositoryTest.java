package com.coffeeshop.client.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.coffeeshop.client.loyalty.DealItem;
import com.coffeeshop.client.loyalty.LoyaltyStore;
import com.coffeeshop.client.loyalty.VoucherVisual;
import com.coffeeshop.client.model.Voucher;
import com.coffeeshop.client.model.VoucherStatus;
import com.coffeeshop.client.model.VoucherType;

import org.junit.After;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class VoucherRepositoryTest {

    @After
    public void tearDown() {
        LoyaltyStore.getInstance().replaceAvailableFromServer(Collections.emptyList());
        LoyaltyStore.getInstance().replaceUsedOrExpiredFromServer(Collections.emptyList());
    }

    @Test
    public void noHardcodedMockVouchersWhenEmpty() {
        LoyaltyStore.getInstance().replaceAvailableFromServer(Collections.emptyList());
        LoyaltyStore.getInstance().replaceUsedOrExpiredFromServer(Collections.emptyList());
        assertTrue(VoucherRepository.getAllVouchers().isEmpty());
        assertNull(VoucherRepository.getVoucherByCode("GIAM20"));
    }

    @Test
    public void mapsRealBackendVoucherFieldsAndUserVoucherId() {
        DealItem percent = new DealItem(
                "TET2027",
                "Giảm 15%",
                "Đơn từ 80.000đ · Tối đa 25.000đ",
                "31/01/2027",
                VoucherVisual.Kind.PERCENT,
                null,
                "15%",
                "GIẢM",
                false,
                0,
                false,
                42L,
                10L,
                "PERCENT",
                15,
                80000,
                25000,
                true,
                null);
        DealItem freeship = new DealItem(
                "SHIPZERO",
                "Miễn phí giao hàng",
                "Đơn từ 50.000đ",
                "31/01/2027",
                VoucherVisual.Kind.FREESHIP,
                null,
                "",
                "FREESHIP",
                true,
                0,
                false,
                43L,
                11L,
                "FREESHIP",
                0,
                50000,
                null,
                true,
                null);
        LoyaltyStore.getInstance().replaceAvailableFromServer(Arrays.asList(percent, freeship));

        Voucher v1 = VoucherRepository.getVoucherByCode("TET2027");
        assertNotNull(v1);
        assertEquals(VoucherType.PERCENT, v1.type);
        assertEquals(15, v1.value);
        assertEquals(80000, v1.minOrder);
        assertEquals(Integer.valueOf(25000), v1.maxDiscount);
        assertEquals(Long.valueOf(42L), VoucherRepository.getUserVoucherId("TET2027"));
        assertEquals(15000, VoucherRepository.calculateDiscount(v1, 100000, 15000));
        assertEquals(25000, VoucherRepository.calculateDiscount(v1, 200000, 15000));

        Voucher v2 = VoucherRepository.getVoucherByCode("SHIPZERO");
        assertNotNull(v2);
        assertEquals(VoucherType.FREESHIP, v2.type);
        assertEquals(50000, v2.minOrder);
        assertEquals(Long.valueOf(43L), VoucherRepository.getUserVoucherId("SHIPZERO"));
        assertEquals(15000, VoucherRepository.calculateDiscount(v2, 80000, 15000));
    }
}
