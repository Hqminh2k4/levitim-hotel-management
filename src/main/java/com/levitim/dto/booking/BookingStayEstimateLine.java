package com.levitim.dto.booking;

import java.math.BigDecimal;

/**
 * Một dòng chi tiết trong {@link BookingStayEstimate}.
 */
public record BookingStayEstimateLine(
        String roomDisplayName,
        String roomTypeName,
        long units,
        String unitLabelVi,
        BigDecimal unitPrice,
        BigDecimal lineTotal
) {
}
