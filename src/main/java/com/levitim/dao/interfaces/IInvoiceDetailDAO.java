package com.levitim.dao.interfaces;

import com.levitim.dto.dashboard.DashboardTopServiceRow;
import com.levitim.dto.dashboard.RoomTypeShare;
import com.levitim.dto.stats.NamedAmountRow;
import com.levitim.entities.InvoiceDetail;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface IInvoiceDetailDAO {

    void insertLine(String lineItemId,
                    String invoiceId,
                    String reservationDetailId,
                    String lineType,
                    String referenceId,
                    String descriptionText,
                    BigDecimal quantity,
                    String unitOfMeasure,
                    BigDecimal unitPrice,
                    BigDecimal taxAmount,
                    BigDecimal totalAmount,
                    LocalDateTime chargeStartTime,
                    LocalDateTime chargeEndTime,
                    String remarks) throws SQLException;

    List<InvoiceDetail> findByInvoiceId(String invoiceId) throws SQLException;

    boolean existsLine(String invoiceId,
                       String reservationDetailId,
                       String lineType,
                       String referenceId) throws SQLException;

    /** Top mô tả dòng ServiceCharge theo tổng tiền (gần đây). Truyền số tháng lùi âm (ví dụ {@code -3}). */
    List<DashboardTopServiceRow> findTopServiceChargeByDescription(int lookbackMonths, int limit) throws SQLException;

    List<NamedAmountRow> sumServiceChargeByDescription(LocalDate fromInclusive, LocalDate toInclusive) throws SQLException;

    List<NamedAmountRow> sumRoomChargeByRoomType(LocalDate fromInclusive, LocalDate toInclusive) throws SQLException;

    List<RoomTypeShare> findPaidRoomTypeShareByIssueYear(int year) throws SQLException;
}
