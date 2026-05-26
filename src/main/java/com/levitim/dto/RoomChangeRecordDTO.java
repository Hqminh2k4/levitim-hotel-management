package com.levitim.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class RoomChangeRecordDTO {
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
}
