package com.levitim.dto.document;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DocumentExpenseVoucherRow(
        String voucherId,
        String shiftRecordId,
        String requesterStaffId,
        String requesterName,
        BigDecimal expenseAmount,
        LocalDateTime expenseDate,
        String remarks,
        String approvalStatus,
        String approvedByStaffId,
        String approvedByName,
        LocalDateTime approvedAt,
        String approvalRemarks
) {
}
