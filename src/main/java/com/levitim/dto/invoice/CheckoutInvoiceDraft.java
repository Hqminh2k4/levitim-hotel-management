package com.levitim.dto.invoice;

import java.time.LocalDateTime;
import java.util.List;

public record CheckoutInvoiceDraft(
        String invoiceId,
        String reservationId,
        String bookingType,
        String statusReservation,
        String staffId,
        String staffName,
        String representativeGuestName,
        String representativeGuestPhone,
        LocalDateTime issueTime,
        LocalDateTime expectedCheckIn,
        LocalDateTime expectedCheckOut,
        String promoCode,
        List<CheckoutInvoiceRoomLine> rooms,
        List<CheckoutInvoiceRoomBreakdown> roomBreakdowns,
        CheckoutInvoiceTotals totals) {
}
