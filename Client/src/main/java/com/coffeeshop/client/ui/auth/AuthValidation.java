package com.coffeeshop.client.ui.auth;

import com.coffeeshop.client.R;
import java.util.Locale;
import java.util.regex.Pattern;

public final class AuthValidation {
    private static final Pattern VN_PHONE = Pattern.compile("^(?:0|\\+?84)(?:3|5|7|8|9)[0-9]{8}$");
    private static final Pattern EMAIL = Pattern.compile(
            "^[A-Za-z0-9_%+-]+(?:\\.[A-Za-z0-9_%+-]+)*@[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?)*\\.[A-Za-z]{2,}$");
    private static final java.util.Set<String> TYPO_DOMAINS = new java.util.HashSet<>(java.util.Arrays.asList(
            "gail.com", "gamil.com", "gmial.com", "gnail.com", "gmal.com", "gmaill.com", "gimail.com",
            "yaho.com", "yahoo.con", "outlok.com", "outlook.con", "hotmal.com", "hotmail.con",
            "icloud.con"
    ));

    public enum Error { NAME_REQUIRED, NAME_TOO_SHORT, NAME_TOO_LONG, EMAIL_REQUIRED, EMAIL_INVALID, PASSWORD_REQUIRED, PASSWORD_RULE, PASSWORD_MISMATCH, PHONE_INVALID, NOTE_TOO_LONG }

    private AuthValidation() { }

    public static boolean isValidIdentifier(String value) {
        String input = value == null ? "" : value.trim();
        return isValidEmail(input) || VN_PHONE.matcher(input).matches();
    }

    public static boolean isValidEmail(String value) {
        if (value == null) return false;
        String email = value.trim();
        if (email.length() > 100 || !EMAIL.matcher(email).matches()) return false;
        int at = email.indexOf('@');
        String domain = email.substring(at + 1).toLowerCase(Locale.ROOT);
        if ((domain.startsWith("gmail.") && !"gmail.com".equals(domain)) || TYPO_DOMAINS.contains(domain)) {
            return false;
        }
        return true;
    }

    public static Error validateName(String value) {
        String name = value == null ? "" : value.trim();
        if (name.isEmpty()) return Error.NAME_REQUIRED;
        if (name.length() < 2) return Error.NAME_TOO_SHORT;
        if (name.length() > 100) return Error.NAME_TOO_LONG;
        return null;
    }

    public static Error validateEmail(String value) {
        String email = value == null ? "" : value.trim();
        if (email.isEmpty()) return Error.EMAIL_REQUIRED;
        return isValidEmail(email) ? null : Error.EMAIL_INVALID;
    }

    public static Error validatePasswordLogin(String value) { return value == null || value.isEmpty() ? Error.PASSWORD_REQUIRED : null; }

    public static Error validatePasswordRegister(String value) {
        if (value == null || value.length() < 8 || value.length() > 64) return Error.PASSWORD_RULE;
        boolean letter=false, digit=false;
        for (int i=0;i<value.length();i++) { char ch=value.charAt(i); letter |= Character.isLetter(ch); digit |= Character.isDigit(ch); }
        return letter && digit ? null : Error.PASSWORD_RULE;
    }

    public static Error validateConfirmPassword(String password, String confirm) { return password != null && password.equals(confirm) ? null : Error.PASSWORD_MISMATCH; }
    public static Error validatePhone(String value, boolean required) {
        String phone = value == null ? "" : value.trim().replace(" ", "").replace("-", "");
        if (phone.isEmpty()) return required ? Error.PHONE_INVALID : null;
        return VN_PHONE.matcher(phone).matches() ? null : Error.PHONE_INVALID;
    }
    public static Error validateNote(String value, int max) { return value != null && value.length() > max ? Error.NOTE_TOO_LONG : null; }

    public static int messageRes(Error error) {
        if (error == null) return 0;
        switch (error) {
            case NAME_REQUIRED: return R.string.validation_name_required;
            case NAME_TOO_SHORT: return R.string.validation_name_short;
            case NAME_TOO_LONG: return R.string.validation_name_long;
            case EMAIL_REQUIRED: return R.string.validation_email_required;
            case EMAIL_INVALID: return R.string.validation_email_invalid;
            case PASSWORD_REQUIRED: return R.string.validation_password_required;
            case PASSWORD_RULE: return R.string.validation_password_rule;
            case PASSWORD_MISMATCH: return R.string.validation_password_mismatch;
            case PHONE_INVALID: return R.string.validation_phone_invalid;
            default: return R.string.checkout_note_too_long;
        }
    }

    public static boolean isStrongEnoughPassword(String password) {
        if (password == null || password.length() < 8) return false;
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (int i = 0; i < password.length(); i++) {
            char ch = password.charAt(i);
            if (Character.isLetter(ch)) hasLetter = true;
            if (Character.isDigit(ch)) hasDigit = true;
        }
        return hasLetter && hasDigit;
    }

    public static String normalizeIdentifier(String value) {
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (normalized.contains("@")) return normalized;
        normalized = normalized.replace(" ", "").replace("-", "");
        if (normalized.startsWith("+84")) return "0" + normalized.substring(3);
        if (normalized.startsWith("84") && normalized.length() == 11) return "0" + normalized.substring(2);
        return normalized;
    }

    /** Chuyển email hoặc SĐT Việt Nam sang định dạng email hợp lệ để gửi lên backend (@Email). */
    public static String toBackendEmail(String value) {
        String normalized = normalizeIdentifier(value == null ? "" : value);
        if (normalized.isEmpty() || normalized.contains("@")) return normalized;
        return normalized + "@phone.mocmien.vn";
    }
}
