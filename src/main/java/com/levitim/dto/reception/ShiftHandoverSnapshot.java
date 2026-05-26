package com.levitim.dto.reception;

import java.math.BigDecimal;
import java.time.LocalDateTime;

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
        String remarks,
        boolean vaulted,
        BigDecimal activeDepositTotal,
        BigDecimal activeDepositCash,
        BigDecimal activeDepositTransfer
) {
}
