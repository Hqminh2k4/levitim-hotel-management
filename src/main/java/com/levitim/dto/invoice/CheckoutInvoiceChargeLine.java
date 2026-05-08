package com.levitim.dto.invoice;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CheckoutInvoiceChargeLine(
        String type,
        String referenceId,
        String description,
        BigDecimal quantity,
        String unit,
        BigDecimal unitPrice,
        BigDecimal amount,
        LocalDateTime startTime,
        LocalDateTime endTime,
        String note) {
}
