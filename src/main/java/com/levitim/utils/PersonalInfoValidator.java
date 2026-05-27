package com.levitim.utils;

import java.text.Normalizer;
import java.util.regex.Pattern;

public final class PersonalInfoValidator {

    private static final Pattern VIETNAM_CCCD = Pattern.compile("\\d{12}");
    private static final Pattern PASSPORT = Pattern.compile("(?=.*[A-Za-z])[A-Za-z0-9]{6,15}");
    private static final Pattern PHONE = Pattern.compile("\\+?\\d{8,15}");
    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern NAME = Pattern.compile("[\\p{L}][\\p{L}\\p{M} .'-]{1,79}");
    private static final Pattern NATIONALITY = Pattern.compile("[\\p{L}][\\p{L}\\p{M} .'-]{1,49}");

    private PersonalInfoValidator() {
    }

    public static String normalizeName(String value) {
        return collapseSpaces(value);
    }

    public static String normalizePhone(String value) {
        if (value == null) {
            return "";
        }
        return value.trim().replaceAll("[\\s().-]+", "");
    }

    public static String normalizeIdentity(String value) {
        if (value == null) {
            return "";
        }
        return value.trim().replaceAll("\\s+", "").toUpperCase();
    }

    public static String normalizeEmail(String value) {
        return value == null ? "" : value.trim().toLowerCase();
    }

    public static String normalizeFreeText(String value, int maxLength) {
        String normalized = collapseSpaces(value);
        if (normalized.length() <= maxLength) {
            return normalized;
        }
        return normalized.substring(0, maxLength).trim();
    }

    public static String validateRequiredName(String value, String fieldLabel) {
        String name = normalizeName(value);
        if (name.isBlank()) {
            return "Nhập " + fieldLabel + ".";
        }
        if (!NAME.matcher(name).matches()) {
            return fieldLabel + " chỉ gồm chữ cái, khoảng trắng và các ký tự . ' -; độ dài 2-80 ký tự.";
        }
        return null;
    }

    public static String validateVietnamCccd(String value, String fieldLabel) {
        String identity = normalizeIdentity(value);
        if (identity.isBlank()) {
            return "Nhập " + fieldLabel + ".";
        }
        if (!VIETNAM_CCCD.matcher(identity).matches()) {
            return fieldLabel + " phải gồm đúng 12 chữ số.";
        }
        return null;
    }

    public static String validatePassport(String value, String fieldLabel) {
        String passport = normalizeIdentity(value);
        if (passport.isBlank()) {
            return "Nhập " + fieldLabel + ".";
        }
        if (!PASSPORT.matcher(passport).matches()) {
            return fieldLabel + " phải gồm 6-15 ký tự chữ/số, không dấu cách, và có ít nhất 1 chữ cái.";
        }
        return null;
    }

    public static String validateGuestIdentity(String value) {
        String identity = normalizeIdentity(value);
        if (identity.isBlank()) {
            return "Nhập CCCD hoặc hộ chiếu.";
        }
        if (VIETNAM_CCCD.matcher(identity).matches() || PASSPORT.matcher(identity).matches()) {
            return null;
        }
        return "CCCD phải đúng 12 chữ số; hộ chiếu phải gồm 6-15 ký tự chữ/số và có ít nhất 1 chữ cái.";
    }

    public static boolean isVietnamCccd(String value) {
        return VIETNAM_CCCD.matcher(normalizeIdentity(value)).matches();
    }

    public static boolean isPassport(String value) {
        return PASSPORT.matcher(normalizeIdentity(value)).matches();
    }

    public static String chooseGuestIdentity(String cccd, String passport) {
        String normalizedCccd = normalizeIdentity(cccd);
        String normalizedPassport = normalizeIdentity(passport);
        if (!normalizedCccd.isBlank() && !normalizedPassport.isBlank()) {
            return null;
        }
        return !normalizedCccd.isBlank() ? normalizedCccd : normalizedPassport;
    }

    public static String validateGuestIdentityChoice(String cccd, String passport) {
        String normalizedCccd = normalizeIdentity(cccd);
        String normalizedPassport = normalizeIdentity(passport);
        if (normalizedCccd.isBlank() && normalizedPassport.isBlank()) {
            return "Nhập CCCD hoặc hộ chiếu.";
        }
        if (!normalizedCccd.isBlank() && !normalizedPassport.isBlank()) {
            return "Chỉ nhập một trong hai: CCCD hoặc hộ chiếu.";
        }
        if (!normalizedCccd.isBlank()) {
            return validateVietnamCccd(normalizedCccd, "CCCD");
        }
        return validatePassport(normalizedPassport, "Hộ chiếu");
    }

    public static String validateRequiredPhone(String value) {
        String phone = normalizePhone(value);
        if (phone.isBlank()) {
            return "Nhập SĐT.";
        }
        if (!PHONE.matcher(phone).matches()) {
            return "SĐT chỉ gồm 8-15 chữ số, có thể có dấu + ở đầu.";
        }
        return null;
    }

    public static String validateOptionalEmail(String value) {
        String email = normalizeEmail(value);
        if (email.isBlank()) {
            return null;
        }
        if (email.length() > 100) {
            return "Email tối đa 100 ký tự.";
        }
        if (!EMAIL.matcher(email).matches()) {
            return "Email không hợp lệ.";
        }
        return null;
    }

    public static String validateRequiredEmail(String value) {
        String email = normalizeEmail(value);
        if (email.isBlank()) {
            return "Nhập email.";
        }
        return validateOptionalEmail(email);
    }

    public static String validateOptionalNationality(String value) {
        String nationality = normalizeName(value);
        if (nationality.isBlank()) {
            return null;
        }
        if (!NATIONALITY.matcher(nationality).matches()) {
            return "Quốc tịch chỉ gồm chữ cái, khoảng trắng và các ký tự . ' -; độ dài 2-50 ký tự.";
        }
        return null;
    }

    private static String collapseSpaces(String value) {
        if (value == null) {
            return "";
        }
        return Normalizer.normalize(value.trim(), Normalizer.Form.NFC).replaceAll("\\s+", " ");
    }
}
