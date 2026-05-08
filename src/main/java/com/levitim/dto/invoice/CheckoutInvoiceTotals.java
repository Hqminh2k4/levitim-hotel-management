package com.levitim.dto.invoice;

import java.math.BigDecimal;

public record CheckoutInvoiceTotals(
        BigDecimal totalRoom,
        BigDecimal totalService,
        BigDecimal totalSurcharge,
        BigDecimal totalDiscount,
        BigDecimal totalDeposit,
        BigDecimal totalRefunded,
        BigDecimal grossAmount,
        BigDecimal netPayable) {
}
