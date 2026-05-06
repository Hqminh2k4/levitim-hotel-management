package com.levitim.dto.document;

import java.time.LocalDateTime;

/** Dòng tra cứu phiếu đặt phòng (Reservation). */
public record DocumentReservationLookupRow(
        String reservationId,
        LocalDateTime bookingDate,
        String bookingType,
        String statusReservation,
        LocalDateTime expectedCheckIn,
        LocalDateTime expectedCheckOut,
        Integer adultCount,
        String staffId
) {
}
