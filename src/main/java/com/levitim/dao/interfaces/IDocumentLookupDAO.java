package com.levitim.dao.interfaces;

import com.levitim.dto.document.DocumentDepositReceiptRow;
import com.levitim.dto.document.DocumentExpenseVoucherRow;
import com.levitim.dto.document.DocumentRefundReceiptRow;
import com.levitim.dto.document.DocumentReservationLookupRow;
import com.levitim.dto.document.DocumentRoomChangeRow;
import com.levitim.dto.document.DocumentStayExtensionRow;
import com.levitim.dto.document.DocumentSurchargeRow;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Tra cứu chứng từ (chỉ đọc) cho màn Quản lý chứng từ.
 */
public interface IDocumentLookupDAO {

    List<DocumentReservationLookupRow> searchReservations(
            String reservationIdContains,
            String bookingTypeOrBlank,
            String statusOrBlank,
            LocalDate fromDateOrNull,
            LocalDate toDateOrNull
    ) throws SQLException;

    List<DocumentDepositReceiptRow> searchDepositReceipts(
            String anyCodeContains,
            LocalDate fromDateOrNull,
            LocalDate toDateOrNull
    ) throws SQLException;

    List<DocumentRoomChangeRow> searchRoomChanges(
            String anyCodeContains,
            LocalDate fromDateOrNull,
            LocalDate toDateOrNull
    ) throws SQLException;

    List<DocumentStayExtensionRow> searchStayExtensions(
            String anyCodeContains,
            LocalDate fromDateOrNull,
            LocalDate toDateOrNull
    ) throws SQLException;

    List<DocumentRefundReceiptRow> searchRefundReceipts(
            String anyCodeContains,
            LocalDate fromDateOrNull,
            LocalDate toDateOrNull
    ) throws SQLException;

    List<DocumentSurchargeRow> searchSurcharges(
            String anyCodeContains,
            LocalDate fromDateOrNull,
            LocalDate toDateOrNull
    ) throws SQLException;

    List<DocumentExpenseVoucherRow> searchExpenseVouchers(
            String anyCodeContains,
            String approvalStatusOrBlank,
            LocalDate fromDateOrNull,
            LocalDate toDateOrNull
    ) throws SQLException;
}
