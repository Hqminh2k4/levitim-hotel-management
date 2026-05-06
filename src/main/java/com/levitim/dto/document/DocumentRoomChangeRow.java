package com.levitim.dto.document;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DocumentRoomChangeRow(
        String recordId,
        String reservationDetailId,
        String reservationId,
        String oldRoomId,
        String newRoomId,
        BigDecimal oldUnitPrice,
        BigDecimal newUnitPrice,
        LocalDateTime createdAt,
        String staffId
) {
}
