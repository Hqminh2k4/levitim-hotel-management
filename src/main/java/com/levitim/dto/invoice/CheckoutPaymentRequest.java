package com.levitim.dto.invoice;

import java.math.BigDecimal;

public record CheckoutPaymentRequest(
        String reservationId,
        String staffId,
        boolean bankTransfer,
        BigDecimal cashReceived,
        String transferNote) {
}
