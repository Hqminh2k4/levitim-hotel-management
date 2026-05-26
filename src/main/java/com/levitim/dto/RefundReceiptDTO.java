package com.levitim.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class RefundReceiptDTO {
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
}
