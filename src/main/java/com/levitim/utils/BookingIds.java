package com.levitim.utils;

import java.util.UUID;

public final class BookingIds {

    private BookingIds() {
    }

    public static String prefixed(String prefix) {
        return prefix + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
    }
}
