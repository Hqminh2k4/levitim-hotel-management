package com.levitim.dto.document;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DocumentSurchargeRow(
        String surchargeId,
        String reservationDetailId,
        String reservationId,
        LocalDateTime createdAt,
        String createdByStaffId,
        int timeLineCount,
        int damageLineCount,
        BigDecimal timeAmount,
        BigDecimal damageAmount,
        BigDecimal totalAmount,
        String remarks
) {
}
