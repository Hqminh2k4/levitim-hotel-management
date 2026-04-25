package com.levitim.utils;

public final class ValidationUtils {
    private ValidationUtils() {
    }

    public static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    public static boolean isVietnamPhone(String phone) {
        if (isBlank(phone)) {
            return false;
        }
        String normalized = phone.trim();
        return normalized.startsWith("0")
                && normalized.matches("^\\d+$")
                && normalized.length() >= 10
                && normalized.length() <= 11;
    }

    public static boolean isCitizenIdLike(String cccd) {
        if (isBlank(cccd)) {
            return false;
        }
        String normalized = cccd.trim();
        return normalized.length() >= 8 && normalized.length() <= 20;
    }
}
