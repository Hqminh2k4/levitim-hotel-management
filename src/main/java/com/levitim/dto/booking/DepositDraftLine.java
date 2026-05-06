package com.levitim.dto.booking;

import java.math.BigDecimal;

/**
 * Một dòng cọc dự kiến theo {@link com.levitim.entities.ReservationDetail} trước khi xác nhận thanh toán.
 */
public record DepositDraftLine(String reservationDetailId, BigDecimal expectedAmount) {
}
