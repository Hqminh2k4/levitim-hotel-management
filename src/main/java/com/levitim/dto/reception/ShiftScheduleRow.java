package com.levitim.dto.reception;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ShiftScheduleRow(
        String recordId,
        String shiftId,
        String staffId,
        String staffName,
        LocalDateTime workingDate,
        LocalDateTime scheduledStart,
        LocalDateTime scheduledEnd,
        LocalDateTime actualOpenTime,
        LocalDateTime actualCloseTime,
        BigDecimal shiftRevenue,
        String status,
        String remarks
) {
}
