package com.levitim.dao.interfaces;

import com.levitim.dto.booking.DepositReceiptSlice;
import com.levitim.dto.booking.PendingDepositRowDto;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Persistence for {@code DepositReceipt} (final.sql).
 */
public interface IDepositReceiptDAO {

    List<PendingDepositRowDto> findPendingDepositRows() throws SQLException;

    boolean isReservationReadyForPayment(String reservationId) throws SQLException;

    void insertDepositReceipt(String receiptId,
                              String staffId,
                              String shiftRecordId,
                              String reservationDetailId,
                              BigDecimal depositAmount,
                              boolean bankTransfer,
                              String remarks,
                              LocalDateTime paymentTime) throws SQLException;

    BigDecimal sumDepositAmountForReservation(String reservationId) throws SQLException;

    BigDecimal sumDepositAmountForDetail(String reservationDetailId) throws SQLException;

    List<DepositReceiptSlice> listDepositReceiptsForDetail(String reservationDetailId) throws SQLException;
}
