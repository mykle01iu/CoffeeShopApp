package com.coffeeshop.client.ui.auth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class AuthValidationTest {
    @Test public void validatesNames() {
        assertEquals(AuthValidation.Error.NAME_REQUIRED, AuthValidation.validateName("  "));
        assertEquals(AuthValidation.Error.NAME_TOO_SHORT, AuthValidation.validateName("A"));
        assertEquals(AuthValidation.Error.NAME_TOO_LONG, AuthValidation.validateName(repeat('a', 101)));
        assertNull(AuthValidation.validateName(" An"));
    }
    @Test public void validatesEmail() {
        assertEquals(AuthValidation.Error.EMAIL_REQUIRED, AuthValidation.validateEmail(" "));
        assertEquals(AuthValidation.Error.EMAIL_INVALID, AuthValidation.validateEmail("abc@"));
        assertEquals(AuthValidation.Error.EMAIL_INVALID, AuthValidation.validateEmail("a..b@gmail.com"));
        assertEquals(AuthValidation.Error.EMAIL_INVALID, AuthValidation.validateEmail(".a@gmail.com"));
        assertEquals(AuthValidation.Error.EMAIL_INVALID, AuthValidation.validateEmail("a@gmail.con"));
        assertEquals(AuthValidation.Error.EMAIL_INVALID, AuthValidation.validateEmail("a@gail.com"));
        assertEquals(AuthValidation.Error.EMAIL_INVALID, AuthValidation.validateEmail("a@gmial.com"));
        assertNull(AuthValidation.validateEmail("user@example.com"));
    }
    @Test public void distinguishesLoginAndRegistrationPasswords() {
        assertEquals(AuthValidation.Error.PASSWORD_REQUIRED, AuthValidation.validatePasswordLogin(""));
        assertNull(AuthValidation.validatePasswordLogin("123456"));
        assertEquals(AuthValidation.Error.PASSWORD_RULE, AuthValidation.validatePasswordRegister("12345678"));
        assertNull(AuthValidation.validatePasswordRegister("coffee123"));
    }
    @Test public void validatesPhoneAndNote() {
        assertNull(AuthValidation.validatePhone("", false));
        assertEquals(AuthValidation.Error.PHONE_INVALID, AuthValidation.validatePhone("12345", true));
        assertNull(AuthValidation.validatePhone("0912345678", true));
        assertEquals(AuthValidation.Error.NOTE_TOO_LONG, AuthValidation.validateNote(repeat('x', 201), 200));
    }
    @Test public void validatesIdentifierAndBackendEmail() {
        assertTrue(AuthValidation.isValidIdentifier("demo@example.com"));
        assertTrue(AuthValidation.isValidIdentifier("0912345678"));
        assertTrue(AuthValidation.isValidIdentifier("+84912345678"));
        assertFalse(AuthValidation.isValidIdentifier("12345"));
        assertEquals("demo@example.com", AuthValidation.toBackendEmail(" Demo@example.com "));
        assertEquals("0912345678@phone.mocmien.vn", AuthValidation.toBackendEmail("+84912345678"));
        assertEquals("0912345678@phone.mocmien.vn", AuthValidation.toBackendEmail("0912345678"));
    }
    private static String repeat(char value, int count) { StringBuilder result=new StringBuilder(); for(int i=0;i<count;i++) result.append(value); return result.toString(); }
}
