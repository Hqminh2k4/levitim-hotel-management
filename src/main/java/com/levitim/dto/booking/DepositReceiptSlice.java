package com.levitim.dto.booking;

import java.math.BigDecimal;

/**
 * Một phiếu thu cọc gắn {@code ReservationDetail} (dùng khi hoàn tiền theo từng receipt).
 */
public record DepositReceiptSlice(String receiptId, BigDecimal depositAmount, boolean bankTransfer) {
}
