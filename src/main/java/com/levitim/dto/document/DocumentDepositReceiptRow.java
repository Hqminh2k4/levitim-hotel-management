package com.levitim.dto.document;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DocumentDepositReceiptRow(
        String receiptId,
        String reservationDetailId,
        String reservationId,
        BigDecimal depositAmount,
        LocalDateTime paymentTime,
        String paymentMethodLabel,
        String staffId
) {
}
