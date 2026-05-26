package com.levitim.utils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public final class EffectiveDateRanges {

    private EffectiveDateRanges() {
    }

    public static boolean isEffectiveNow(LocalDateTime validFrom, LocalDateTime validTo) {
        return isEffectiveAt(validFrom, validTo, LocalDateTime.now());
    }

    public static boolean isEffectiveOn(LocalDateTime validFrom, LocalDateTime validTo, LocalDate date) {
        if (date == null) {
            return false;
        }
        return isEffectiveAt(validFrom, validTo, LocalDateTime.of(date, LocalTime.NOON));
    }

    public static boolean isEffectiveAt(LocalDateTime validFrom, LocalDateTime validTo, LocalDateTime at) {
        if (validFrom == null || at == null) {
            return false;
        }
        return !at.isBefore(validFrom) && (validTo == null || !at.isAfter(validTo));
    }
}
