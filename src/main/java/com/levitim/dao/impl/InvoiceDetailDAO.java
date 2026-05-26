package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IInvoiceDetailDAO;
import com.levitim.dto.dashboard.DashboardTopServiceRow;
import com.levitim.dto.dashboard.RoomTypeShare;
import com.levitim.dto.stats.NamedAmountRow;
import com.levitim.entities.InvoiceDetail;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class InvoiceDetailDAO implements IInvoiceDetailDAO {

    private static final String INSERT = """
            INSERT INTO InvoiceDetail (lineItemId, invoiceId, reservationDetailId, lineType, referenceId, descriptionText,
                quantity, unitOfMeasure, unitPrice, taxAmount, totalAmount, chargeStartTime, chargeEndTime, remarks)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String SELECT_BY_INVOICE = """
            SELECT d.lineItemId, d.invoiceId, d.reservationDetailId, d.lineType, d.referenceId, d.descriptionText,
                   d.quantity, d.unitOfMeasure, d.unitPrice, d.taxAmount, d.totalAmount, d.chargeStartTime, d.chargeEndTime, d.remarks,
                   rd.roomId, r.roomName
            FROM InvoiceDetail d
            LEFT JOIN ReservationDetail rd ON rd.detailId = d.reservationDetailId
            LEFT JOIN Room r ON r.roomId = rd.roomId
            WHERE d.invoiceId = ?
            ORDER BY COALESCE(r.roomName, rd.roomId, ''), d.lineItemId
            """;

    private static final String EXISTS_LINE = """
            SELECT TOP (1) 1
            FROM InvoiceDetail
            WHERE invoiceId = ?
              AND reservationDetailId = ?
              AND lineType = ?
              AND referenceId = ?
            """;

    private static final String TOP_SERVICE = """
            SELECT TOP (?)
              d.descriptionText AS label,
              SUM(d.totalAmount) AS totalAmt,
              CASE
                WHEN SUM(COALESCE(d.quantity, CAST(1 AS DECIMAL(18, 4)))) > 0
                  THEN SUM(ISNULL(d.unitPrice, 0) * COALESCE(d.quantity, CAST(1 AS DECIMAL(18, 4))))
                       / SUM(COALESCE(d.quantity, CAST(1 AS DECIMAL(18, 4))))
                ELSE AVG(ISNULL(d.unitPrice, 0))
              END AS avgUnit
            FROM InvoiceDetail d
            INNER JOIN Invoice i ON i.invoiceId = d.invoiceId
            WHERE d.lineType = 'ServiceCharge'
              AND i.issueDate >= DATEADD(MONTH, ?, CAST(GETDATE() AS DATETIME2))
            GROUP BY d.descriptionText
            ORDER BY SUM(d.totalAmount) DESC
            """;

    private static final String SUM_SVC_BY_DESC = """
            SELECT d.descriptionText AS label, SUM(d.totalAmount) AS amt
            FROM InvoiceDetail d
            INNER JOIN Invoice i ON i.invoiceId = d.invoiceId
            WHERE d.lineType = 'ServiceCharge'
              AND CAST(i.issueDate AS DATE) >= ? AND CAST(i.issueDate AS DATE) <= ?
            GROUP BY d.descriptionText
            ORDER BY SUM(d.totalAmount) DESC
            """;

    private static final String SUM_ROOM_BY_TYPE = """
            SELECT rt.typeName AS label, SUM(d.totalAmount) AS amt
            FROM InvoiceDetail d
            INNER JOIN Invoice i ON i.invoiceId = d.invoiceId
            INNER JOIN ReservationDetail rd ON rd.detailId = d.reservationDetailId
            INNER JOIN Room rm ON rm.roomId = rd.roomId
            INNER JOIN RoomType rt ON rt.roomTypeId = rm.roomTypeId
            WHERE d.lineType = 'RoomCharge'
              AND CAST(i.issueDate AS DATE) >= ? AND CAST(i.issueDate AS DATE) <= ?
            GROUP BY rt.roomTypeId, rt.typeName
            ORDER BY SUM(d.totalAmount) DESC
            """;

    private static final String PAID_ROOM_TYPE_SHARE = """
            SELECT rt.typeName AS label, COUNT(DISTINCT d.reservationDetailId) AS paidRooms
            FROM InvoiceDetail d
            INNER JOIN Invoice i ON i.invoiceId = d.invoiceId
            INNER JOIN ReservationDetail rd ON rd.detailId = d.reservationDetailId
            INNER JOIN Room rm ON rm.roomId = rd.roomId
            INNER JOIN RoomType rt ON rt.roomTypeId = rm.roomTypeId
            WHERE d.lineType = 'RoomCharge'
              AND d.reservationDetailId IS NOT NULL
              AND i.paymentDate IS NOT NULL
              AND YEAR(i.issueDate) = ?
            GROUP BY rt.roomTypeId, rt.typeName
            ORDER BY COUNT(DISTINCT d.reservationDetailId) DESC
            """;

    @Override
    public void insertLine(String lineItemId,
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
                           String remarks) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setString(1, lineItemId);
            ps.setString(2, invoiceId);
            ps.setString(3, reservationDetailId);
            ps.setString(4, lineType);
            ps.setString(5, referenceId);
            ps.setString(6, descriptionText);
            ps.setBigDecimal(7, quantity);
            ps.setString(8, unitOfMeasure);
            ps.setBigDecimal(9, unitPrice);
            ps.setBigDecimal(10, taxAmount != null ? taxAmount : BigDecimal.ZERO);
            ps.setBigDecimal(11, totalAmount);
            ps.setTimestamp(12, chargeStartTime != null ? Timestamp.valueOf(chargeStartTime) : null);
            ps.setTimestamp(13, chargeEndTime != null ? Timestamp.valueOf(chargeEndTime) : null);
            ps.setString(14, remarks);
            ps.executeUpdate();
        }
    }

    @Override
    public List<InvoiceDetail> findByInvoiceId(String invoiceId) throws SQLException {
        if (invoiceId == null || invoiceId.isBlank()) {
            return List.of();
        }
        List<InvoiceDetail> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BY_INVOICE)) {
            ps.setString(1, invoiceId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    InvoiceDetail d = new InvoiceDetail();
                    d.setLineItemId(rs.getString("lineItemId"));
                    d.setInvoiceId(rs.getString("invoiceId"));
                    d.setReservationDetailId(rs.getString("reservationDetailId"));
                    d.setLineType(rs.getString("lineType"));
                    d.setReferenceId(rs.getString("referenceId"));
                    d.setDescriptionText(rs.getString("descriptionText"));
                    d.setQuantity(rs.getBigDecimal("quantity"));
                    d.setUnitOfMeasure(rs.getString("unitOfMeasure"));
                    d.setUnitPrice(rs.getBigDecimal("unitPrice"));
                    d.setTaxAmount(rs.getBigDecimal("taxAmount"));
                    d.setTotalAmount(rs.getBigDecimal("totalAmount"));
                    d.setRoomId(rs.getString("roomId"));
                    d.setRoomName(rs.getString("roomName"));
                    Timestamp t0 = rs.getTimestamp("chargeStartTime");
                    if (t0 != null) {
                        d.setChargeStartTime(t0.toLocalDateTime());
                    }
                    Timestamp t1 = rs.getTimestamp("chargeEndTime");
                    if (t1 != null) {
                        d.setChargeEndTime(t1.toLocalDateTime());
                    }
                    d.setRemarks(rs.getString("remarks"));
                    list.add(d);
                }
            }
        }
        return list;
    }

    @Override
    public boolean existsLine(String invoiceId,
                              String reservationDetailId,
                              String lineType,
                              String referenceId) throws SQLException {
        if (invoiceId == null || invoiceId.isBlank()
                || reservationDetailId == null || reservationDetailId.isBlank()
                || lineType == null || lineType.isBlank()
                || referenceId == null || referenceId.isBlank()) {
            return false;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(EXISTS_LINE)) {
            ps.setString(1, invoiceId.trim());
            ps.setString(2, reservationDetailId.trim());
            ps.setString(3, lineType.trim());
            ps.setString(4, referenceId.trim());
            return ps.executeQuery().next();
        }
    }

    @Override
    public List<DashboardTopServiceRow> findTopServiceChargeByDescription(int lookbackMonths, int limit) throws SQLException {
        int cap = Math.max(1, Math.min(limit, 50));
        int monthShift = lookbackMonths <= 0 ? lookbackMonths : -Math.abs(lookbackMonths);
        monthShift = Math.max(-36, monthShift);
        List<DashboardTopServiceRow> out = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(TOP_SERVICE)) {
            ps.setInt(1, cap);
            ps.setInt(2, monthShift);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BigDecimal amt = rs.getBigDecimal("totalAmt");
                    BigDecimal unit = rs.getBigDecimal("avgUnit");
                    out.add(new DashboardTopServiceRow(
                            rs.getString("label"),
                            unit != null ? unit : BigDecimal.ZERO,
                            amt != null ? amt : BigDecimal.ZERO));
                }
            }
        }
        return out;
    }

    @Override
    public List<NamedAmountRow> sumServiceChargeByDescription(LocalDate fromInclusive, LocalDate toInclusive) throws SQLException {
        if (fromInclusive == null || toInclusive == null) {
            return List.of();
        }
        List<NamedAmountRow> out = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SUM_SVC_BY_DESC)) {
            ps.setDate(1, java.sql.Date.valueOf(fromInclusive));
            ps.setDate(2, java.sql.Date.valueOf(toInclusive));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BigDecimal a = rs.getBigDecimal("amt");
                    out.add(new NamedAmountRow(rs.getString("label"), a != null ? a : BigDecimal.ZERO));
                }
            }
        }
        return out;
    }

    @Override
    public List<NamedAmountRow> sumRoomChargeByRoomType(LocalDate fromInclusive, LocalDate toInclusive) throws SQLException {
        if (fromInclusive == null || toInclusive == null) {
            return List.of();
        }
        List<NamedAmountRow> out = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SUM_ROOM_BY_TYPE)) {
            ps.setDate(1, java.sql.Date.valueOf(fromInclusive));
            ps.setDate(2, java.sql.Date.valueOf(toInclusive));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BigDecimal a = rs.getBigDecimal("amt");
                    out.add(new NamedAmountRow(rs.getString("label"), a != null ? a : BigDecimal.ZERO));
                }
            }
        }
        return out;
    }

    @Override
    public List<RoomTypeShare> findPaidRoomTypeShareByIssueYear(int year) throws SQLException {
        List<RoomTypeShare> raw = new ArrayList<>();
        int total = 0;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(PAID_ROOM_TYPE_SHARE)) {
            ps.setInt(1, year);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int count = rs.getInt("paidRooms");
                    total += count;
                    raw.add(new RoomTypeShare(rs.getString("label"), count, 0.0));
                }
            }
        }
        if (total <= 0) {
            return List.of();
        }
        List<RoomTypeShare> out = new ArrayList<>(raw.size());
        for (RoomTypeShare row : raw) {
            double pct = Math.round(row.roomCount() * 1000.0 / total) / 10.0;
            out.add(new RoomTypeShare(row.typeName(), row.roomCount(), pct));
        }
        return out;
    }
}
