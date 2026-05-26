package com.levitim.dao.interfaces;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;

public interface IRefundReceiptDAO {

    /** Tổng đã hoàn (theo phiếu thu cọc thuộc chi tiết). */
    BigDecimal sumRefundedForReservationDetail(String reservationDetailId) throws SQLException;

    BigDecimal sumRefundedForReservation(String reservationId) throws SQLException;

    void insert(String refundId,
                String staffId,
                String shiftRecordId,
                String receiptId,
                BigDecimal refundAmount,
                LocalDateTime refundDate,
                boolean bankTransfer,
                String remarks) throws SQLException;
}
