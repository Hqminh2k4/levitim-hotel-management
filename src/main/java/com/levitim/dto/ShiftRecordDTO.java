package com.levitim.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class ShiftRecordDTO {
    public record ShiftHandoverSnapshot(
            String recordId,
            String shiftId,
            String staffId,
            String staffName,
            String staffEmail,
            LocalDateTime workingDate,
            String floatConfigId,
            LocalDateTime scheduledStart,
            LocalDateTime scheduledEnd,
            LocalDateTime actualOpenTime,
            LocalDateTime actualCloseTime,
            BigDecimal cashCollected,
            BigDecimal transferCollected,
            BigDecimal transferPaidOut,
            BigDecimal shiftRevenue,
            BigDecimal depositDebtTotal,
            BigDecimal depositDebtCash,
            BigDecimal depositDebtTransfer,
            String remarks,
            boolean vaulted
    ) {
    }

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
}
