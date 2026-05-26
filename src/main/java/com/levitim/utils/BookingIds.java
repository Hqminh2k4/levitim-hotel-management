package com.levitim.utils;

import java.util.UUID;

public final class BookingIds {

    private BookingIds() {
    }

    public static String prefixed(String prefix) {
        return prefix + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
    }

    public static String prefixed(String prefix, int maxLength) {
        String normalized = prefix == null ? "" : prefix;
        int suffixLength = Math.max(1, maxLength - normalized.length());
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, Math.min(32, suffixLength)).toUpperCase();
        return normalized + suffix;
    }
}
