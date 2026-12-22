package com.coffeeshop.client.ui.auth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class OtpViewModelTest {

    @Test
    public void maskEmail_masksLocalPartKeepingFirstChar() {
        assertEquals("d•••••@gmail.com", OtpViewModel.maskEmail("demo@gmail.com"));
        assertEquals("a•••••@mocmien.vn", OtpViewModel.maskEmail("a@mocmien.vn"));
    }

    @Test
    public void maskEmail_masksPhoneKeepingPrefixAndLastTwo() {
        assertEquals("090••••00", OtpViewModel.maskEmail("0900000000"));
    }

    @Test
    public void countdown_tracksRemainingMsCorrectly() {
        OtpViewModel vm = new OtpViewModel();
        long start = 1_000_000L;
        vm.resetCountdown(start);
        assertEquals(60_000L, vm.remainingMs(start));
        assertEquals(15_000L, vm.remainingMs(start + 45_000L));
        assertEquals(0L, vm.remainingMs(start + 70_000L));
    }

    @Test
    public void passwordStrength_evaluatesRulesAndScore() {
        assertEquals(0, SetNewPasswordActivity.strengthScore(""));
        assertFalse(SetNewPasswordActivity.isPasswordValid("abc123"));
        assertFalse(SetNewPasswordActivity.isPasswordValid("abcdefgh"));
        assertTrue(SetNewPasswordActivity.isPasswordValid("abc12345"));
        assertEquals(3, SetNewPasswordActivity.strengthScore("abc12345"));
        assertEquals(4, SetNewPasswordActivity.strengthScore("Abc12345!"));
        assertTrue(SetNewPasswordActivity.hasUpperOrSpecial("Abc12345"));
        assertTrue(SetNewPasswordActivity.hasUpperOrSpecial("abc12345!"));
        assertFalse(SetNewPasswordActivity.hasUpperOrSpecial("abc12345"));
    }

    @Test
    public void registerHelpers_computeZodiacAndTetPasswordScore() {
        assertEquals("Ngọ", RegisterActivity.zodiacOf(2002));
        assertEquals("Thìn", RegisterActivity.zodiacOf(2024));
        assertEquals("Tý", RegisterActivity.zodiacOf(2020));
        assertEquals(1, RegisterActivity.tetPasswordScore("abc"));
        assertEquals(2, RegisterActivity.tetPasswordScore("abc12345"));
        assertEquals(3, RegisterActivity.tetPasswordScore("Abc12345"));
        assertEquals(4, RegisterActivity.tetPasswordScore("Abc12345!"));
    }
}
