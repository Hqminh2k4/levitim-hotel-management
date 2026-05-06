package com.levitim.dto.document;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DocumentRefundReceiptRow(
        String refundId,
        String receiptId,
        String reservationDetailId,
        String reservationId,
        BigDecimal refundAmount,
        LocalDateTime refundDate,
        String refundMethodLabel,
        String staffId
) {
}
