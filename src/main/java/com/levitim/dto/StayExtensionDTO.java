package com.levitim.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class StayExtensionDTO {
    public record DocumentStayExtensionRow(
            String extensionId,
            String reservationDetailId,
            String reservationId,
            LocalDateTime oldCheckOutTime,
            LocalDateTime newCheckOutTime,
            BigDecimal oldPrice,
            BigDecimal newPrice,
            LocalDateTime createdAt,
            String createdByStaffId
    ) {
    }
}
