package com.coffeeshop.client.loyalty;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class MemberTierTest {

    @Test
    public void tierOf_matchesThresholds() {
        assertEquals(MemberTier.HAT_MAM, MemberTier.tierOf(0));
        assertEquals(MemberTier.HAT_MAM, MemberTier.tierOf(29));
        assertEquals(MemberTier.CHOI_NON, MemberTier.tierOf(30));
        assertEquals(MemberTier.CHOI_NON, MemberTier.tierOf(199));
        assertEquals(MemberTier.LA_XANH, MemberTier.tierOf(200));
        assertEquals(MemberTier.LA_XANH, MemberTier.tierOf(599));
        assertEquals(MemberTier.HOA_GAO, MemberTier.tierOf(600));
        assertEquals(MemberTier.HOA_GAO, MemberTier.tierOf(9999));
    }

    @Test
    public void progress_computesFractionPerTier() {
        // Hạt Mầm (0..30)
        assertEquals(0.0f, MemberTier.progress(0), 0.001f);
        assertEquals(0.5f, MemberTier.progress(15), 0.001f);
        assertEquals(29f / 30f, MemberTier.progress(29), 0.001f);
        // Chồi Non (30..200)
        assertEquals(0.0f, MemberTier.progress(30), 0.001f);
        assertEquals(0.5f, MemberTier.progress(115), 0.001f);
        assertEquals(169f / 170f, MemberTier.progress(199), 0.001f);
        // Lá Xanh (200..600)
        assertEquals(0.0f, MemberTier.progress(200), 0.001f);
        assertEquals(0.5f, MemberTier.progress(400), 0.001f);
        assertEquals(399f / 400f, MemberTier.progress(599), 0.001f);
        // Hoa Gạo (600+)
        assertEquals(1.0f, MemberTier.progress(600), 0.001f);
        assertEquals(1.0f, MemberTier.progress(9999), 0.001f);
    }

    @Test
    public void pointsToNext_returnsExpectedRemaining() {
        assertEquals(30, MemberTier.pointsToNext(0));
        assertEquals(10, MemberTier.pointsToNext(20));
        assertEquals(1, MemberTier.pointsToNext(29));
        assertEquals(170, MemberTier.pointsToNext(30));
        assertEquals(400, MemberTier.pointsToNext(200));
        assertEquals(1, MemberTier.pointsToNext(599));
        assertEquals(0, MemberTier.pointsToNext(600));
        assertNull(MemberTier.HOA_GAO.nextTier());
    }

    @Test
    public void voucherVisual_mapsKindAndFormats() {
        assertEquals(VoucherVisual.Shade.CARAMEL, VoucherVisual.shadeFor(VoucherVisual.Kind.FREESHIP, 0));
        assertEquals(VoucherVisual.Shade.QUE, VoucherVisual.shadeFor(VoucherVisual.Kind.PERCENT, 0));
        assertEquals(VoucherVisual.Shade.MAT_ONG, VoucherVisual.shadeFor(VoucherVisual.Kind.BOGO, 0));
        assertEquals(VoucherVisual.Shade.MOCHA, VoucherVisual.shadeFor(VoucherVisual.Kind.FIXED, 0));
        assertEquals(VoucherVisual.Shade.CARAMEL, VoucherVisual.shadeFor(VoucherVisual.Kind.UNKNOWN, 0));
        assertEquals(VoucherVisual.Shade.QUE, VoucherVisual.shadeFor(VoucherVisual.Kind.UNKNOWN, 1));

        assertEquals("10.000đ", VoucherVisual.formatMoney(10000));
        assertEquals("120.000đ", VoucherVisual.formatMoney(120000));
        assertEquals("01/01/1970", VoucherVisual.formatDate(0L));
    }
}
