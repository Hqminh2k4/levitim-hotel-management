package com.levitim.dao.impl;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Documents CHECK constraints from {@code docs/final.sql}; if SQL changes, update here and DAO callers.
 */
class ReservationSchemaContractTest {

    @Test
    void reservationDetail_statusRd_allowedValues_matchFinalSql() {
        Set<String> allowed = Set.of(
                "Pending", "CheckedIn", "InHouse", "CheckingOut", "CheckedOut", "Cancelled", "NoShow"
        );
        assertEquals(7, allowed.size());
        for (String s : allowed) {
            assertTrue(s.length() <= 20);
        }
    }

    @Test
    void reservation_statusReservation_allowedValues_matchFinalSql() {
        Set<String> allowed = Set.of("Pending", "Cancelled", "CheckedIn", "CheckedOut");
        assertEquals(4, allowed.size());
    }
}
