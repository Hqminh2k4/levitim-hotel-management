package com.levitim.dto.invoice;

import java.math.BigDecimal;

public record CheckoutInvoiceRoomLine(
        String reservationDetailId,
        String roomId,
        String roomName,
        String roomType,
        BigDecimal unitPrice,
        BigDecimal quantity,
        String unit,
        String durationText,
        BigDecimal amount) {
}
