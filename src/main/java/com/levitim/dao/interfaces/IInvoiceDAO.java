package com.levitim.dao.interfaces;

import com.levitim.entities.Invoice;

import com.levitim.dto.invoice.InvoiceMonthTotal;
import com.levitim.dto.stats.DateAmountRow;
import com.levitim.dto.stats.NamedAmountRow;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface IInvoiceDAO {

    void insertInvoice(String invoiceId,
                       String shiftRecordId,
                       String reservationId,
                       LocalDateTime paymentDate,
                       String promoCode,
                       BigDecimal totalRoomCharge,
                       BigDecimal totalServiceCharge,
                       BigDecimal totalSurcharge,
                       BigDecimal totalDiscount,
                       BigDecimal totalDepositCollected,
                       BigDecimal totalRefunded,
                       BigDecimal netPayableAmount,
                       boolean bankTransfer,
                       String remarks) throws SQLException;

    long countAll() throws SQLException;

    List<Invoice> findRecent(int limit) throws SQLException;

    /** Tổng {@code netPayableAmount} trong tháng (theo {@code issueDate}). */
    BigDecimal sumNetPayableForMonth(int year, int month) throws SQLException;

    /** Tổng {@code totalServiceCharge} trong tháng (theo {@code issueDate}) — F&B / dịch vụ trên HĐ. */
    BigDecimal sumServiceChargeForMonth(int year, int month) throws SQLException;

    List<InvoiceMonthTotal> sumNetPayableByMonth(int year) throws SQLException;

    /** Tổng {@code netPayableAmount} trong năm (theo {@code issueDate}). */
    BigDecimal sumNetPayableForYear(int year) throws SQLException;

    /** Tổng {@code totalServiceCharge} trong năm (theo {@code issueDate}). */
    BigDecimal sumServiceChargeForYear(int year) throws SQLException;

    /**
     * Tra cứu theo mã HĐ / mã phiếu và khoảng {@code issueDate}.
     * {@code keyword} rỗng: không lọc text. {@code from}/{@code to} null: không giới hạn ngày.
     */
    List<Invoice> searchInvoices(String keyword, LocalDate fromIssueDate, LocalDate toIssueDate, int limit) throws SQLException;

    List<Invoice> searchInvoicesByPaymentDate(String invoiceId, LocalDate fromPaymentDate, LocalDate toPaymentDate, int limit) throws SQLException;

    boolean existsForReservation(String reservationId) throws SQLException;

    Optional<String> findInvoiceIdByReservation(String reservationId) throws SQLException;

    void addCancellationRetentionTotals(String invoiceId,
                                        BigDecimal roomChargeDelta,
                                        BigDecimal depositDelta,
                                        BigDecimal refundedDelta,
                                        BigDecimal netPayableDelta) throws SQLException;

    void updatePaymentSnapshot(String invoiceId,
                               LocalDateTime paymentDate,
                               String promoCode,
                               BigDecimal totalRoomCharge,
                               BigDecimal totalServiceCharge,
                               BigDecimal totalSurcharge,
                               BigDecimal totalDiscount,
                               BigDecimal totalDepositCollected,
                               BigDecimal totalRefunded,
                               BigDecimal netPayableAmount,
                               boolean bankTransfer,
                               String remarks) throws SQLException;

    /** Theo {@code Invoice.issueDate} (ngày lập HĐ). */
    List<DateAmountRow> sumNetPayableByIssueDate(LocalDate fromInclusive, LocalDate toInclusive) throws SQLException;

    /**
     * Gắn HĐ với nhân viên qua {@code Invoice.shiftRecordId} → {@code ShiftRecord.staffId}.
     */
    List<NamedAmountRow> sumNetPayableByStaff(LocalDate fromInclusive, LocalDate toInclusive) throws SQLException;

    /**
     * Như {@link #sumNetPayableByStaff} nhưng tách thêm theo ca ({@code ShiftRecord.shiftId} + khung giờ {@code Shift}).
     */
    List<NamedAmountRow> sumNetPayableByStaffShift(LocalDate fromInclusive, LocalDate toInclusive) throws SQLException;
}
