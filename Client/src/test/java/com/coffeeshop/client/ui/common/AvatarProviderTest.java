package com.coffeeshop.client.ui.common;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.coffeeshop.client.R;
import org.junit.Test;

public class AvatarProviderTest {

    @Test
    public void normalizeSalutation_mapsVariantsWithoutGuessing() {
        assertEquals(AvatarProvider.SALUTATION_ANH, AvatarProvider.normalizeSalutation("Anh"));
        assertEquals(AvatarProvider.SALUTATION_ANH, AvatarProvider.normalizeSalutation("Nam"));
        assertEquals(AvatarProvider.SALUTATION_CHI, AvatarProvider.normalizeSalutation("Chị"));
        assertEquals(AvatarProvider.SALUTATION_CHI, AvatarProvider.normalizeSalutation("Nữ"));
        assertNull(AvatarProvider.normalizeSalutation("Khác"));
        assertNull(AvatarProvider.normalizeSalutation(""));
    }

    @Test
    public void defaultDrawableFor_matchesSalutation() {
        assertEquals(R.drawable.avatar_default_male, AvatarProvider.defaultDrawableFor("ANH"));
        assertEquals(R.drawable.avatar_default_female, AvatarProvider.defaultDrawableFor("CHI"));
        assertEquals(R.drawable.avatar_default_male, AvatarProvider.defaultDrawableFor(null));
    }

    @Test
    public void tierRingColor_matchesFourTiersAndGuest() {
        assertEquals(AvatarProvider.RING_GUEST, AvatarProvider.tierRingColor(false, 500));
        assertEquals(AvatarProvider.RING_HAT_MAM, AvatarProvider.tierRingColor(true, 0));
        assertEquals(AvatarProvider.RING_HAT_MAM, AvatarProvider.tierRingColor(true, 29));
        assertEquals(AvatarProvider.RING_CHOI_NON, AvatarProvider.tierRingColor(true, 30));
        assertEquals(AvatarProvider.RING_CHOI_NON, AvatarProvider.tierRingColor(true, 199));
        assertEquals(AvatarProvider.RING_LA_XANH, AvatarProvider.tierRingColor(true, 200));
        assertEquals(AvatarProvider.RING_LA_XANH, AvatarProvider.tierRingColor(true, 599));
        assertEquals(AvatarProvider.RING_HOA_GAO, AvatarProvider.tierRingColor(true, 600));
    }
}
