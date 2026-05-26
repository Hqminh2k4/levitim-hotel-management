package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IInvoiceDAO;
import com.levitim.dto.invoice.InvoiceMonthTotal;
import com.levitim.dto.stats.DateAmountRow;
import com.levitim.dto.stats.NamedAmountRow;
import com.levitim.entities.Invoice;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InvoiceDAO implements IInvoiceDAO {

    private static final String INSERT = """
            INSERT INTO Invoice (invoiceId, shiftRecordId, reservationId, paymentDate, promoCode,
                totalRoomCharge, totalServiceCharge, totalSurcharge, totalDiscount,
                totalDepositCollected, totalRefunded, netPayableAmount, paymentMethod, remarks)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String COUNT_ALL = "SELECT COUNT(*) AS c FROM Invoice";

    private static final String SELECT_RECENT = """
            SELECT TOP (?) invoiceId, issueDate, shiftRecordId, reservationId, paymentDate, promoCode,
                   totalRoomCharge, totalServiceCharge, totalSurcharge, totalDiscount,
                   totalDepositCollected, totalRefunded, netPayableAmount, paymentMethod, remarks
            FROM Invoice
            ORDER BY issueDate DESC
            """;

    private static final String SUM_NET_MONTH = """
            SELECT ISNULL(SUM(netPayableAmount), 0) AS t
            FROM Invoice
            WHERE YEAR(issueDate) = ? AND MONTH(issueDate) = ?
            """;

    private static final String SUM_SERVICE_MONTH = """
            SELECT ISNULL(SUM(totalServiceCharge), 0) AS t
            FROM Invoice
            WHERE YEAR(issueDate) = ? AND MONTH(issueDate) = ?
            """;

    private static final String SUM_NET_BY_MONTH = """
            SELECT MONTH(issueDate) AS m, SUM(netPayableAmount) AS total
            FROM Invoice
            WHERE YEAR(issueDate) = ?
            GROUP BY MONTH(issueDate)
            """;

    private static final String SUM_NET_YEAR = """
            SELECT ISNULL(SUM(netPayableAmount), 0) AS t
            FROM Invoice
            WHERE YEAR(issueDate) = ?
            """;

    private static final String SUM_SERVICE_YEAR = """
            SELECT ISNULL(SUM(totalServiceCharge), 0) AS t
            FROM Invoice
            WHERE YEAR(issueDate) = ?
            """;

    @Override
    public void insertInvoice(String invoiceId,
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
                              String remarks) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setString(1, invoiceId);
            ps.setString(2, shiftRecordId);
            ps.setString(3, reservationId);
            ps.setTimestamp(4, paymentDate != null ? Timestamp.valueOf(paymentDate) : null);
            ps.setString(5, promoCode);
            ps.setBigDecimal(6, nz(totalRoomCharge));
            ps.setBigDecimal(7, nz(totalServiceCharge));
            ps.setBigDecimal(8, nz(totalSurcharge));
            ps.setBigDecimal(9, nz(totalDiscount));
            ps.setBigDecimal(10, nz(totalDepositCollected));
            ps.setBigDecimal(11, nz(totalRefunded));
            ps.setBigDecimal(12, nz(netPayableAmount));
            ps.setBoolean(13, bankTransfer);
            ps.setString(14, remarks);
            ps.executeUpdate();
        }
    }

    private static BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    @Override
    public long countAll() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(COUNT_ALL);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getLong("c");
            }
            return 0L;
        }
    }

    @Override
    public List<Invoice> findRecent(int limit) throws SQLException {
        int cap = Math.max(1, Math.min(limit, 500));
        List<Invoice> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_RECENT)) {
            ps.setInt(1, cap);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapInvoice(rs));
                }
            }
        }
        return list;
    }

    private static Invoice mapInvoice(ResultSet rs) throws SQLException {
        Invoice inv = new Invoice();
        inv.setInvoiceId(rs.getString("invoiceId"));
        Timestamp issue = rs.getTimestamp("issueDate");
        if (issue != null) {
            inv.setIssueDate(issue.toLocalDateTime());
        }
        inv.setShiftRecordId(rs.getString("shiftRecordId"));
        inv.setReservationId(rs.getString("reservationId"));
        Timestamp pay = rs.getTimestamp("paymentDate");
        if (pay != null) {
            inv.setPaymentDate(pay.toLocalDateTime());
        }
        inv.setPromoCode(rs.getString("promoCode"));
        inv.setTotalRoomCharge(rs.getBigDecimal("totalRoomCharge"));
        inv.setTotalServiceCharge(rs.getBigDecimal("totalServiceCharge"));
        inv.setTotalSurcharge(rs.getBigDecimal("totalSurcharge"));
        inv.setTotalDiscount(rs.getBigDecimal("totalDiscount"));
        inv.setTotalDepositCollected(rs.getBigDecimal("totalDepositCollected"));
        inv.setTotalRefunded(rs.getBigDecimal("totalRefunded"));
        inv.setNetPayableAmount(rs.getBigDecimal("netPayableAmount"));
        inv.setPaymentMethod(rs.getObject("paymentMethod") != null ? rs.getBoolean("paymentMethod") : null);
        inv.setRemarks(rs.getString("remarks"));
        return inv;
    }

    @Override
    public BigDecimal sumNetPayableForMonth(int year, int month) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SUM_NET_MONTH)) {
            ps.setInt(1, year);
            ps.setInt(2, month);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getBigDecimal("t") != null ? rs.getBigDecimal("t") : BigDecimal.ZERO;
                }
            }
        }
        return BigDecimal.ZERO;
    }

    @Override
    public BigDecimal sumServiceChargeForMonth(int year, int month) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SUM_SERVICE_MONTH)) {
            ps.setInt(1, year);
            ps.setInt(2, month);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getBigDecimal("t") != null ? rs.getBigDecimal("t") : BigDecimal.ZERO;
                }
            }
        }
        return BigDecimal.ZERO;
    }

    @Override
    public BigDecimal sumNetPayableForYear(int year) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SUM_NET_YEAR)) {
            ps.setInt(1, year);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getBigDecimal("t") != null ? rs.getBigDecimal("t") : BigDecimal.ZERO;
                }
            }
        }
        return BigDecimal.ZERO;
    }

    @Override
    public BigDecimal sumServiceChargeForYear(int year) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SUM_SERVICE_YEAR)) {
            ps.setInt(1, year);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getBigDecimal("t") != null ? rs.getBigDecimal("t") : BigDecimal.ZERO;
                }
            }
        }
        return BigDecimal.ZERO;
    }

    @Override
    public List<InvoiceMonthTotal> sumNetPayableByMonth(int year) throws SQLException {
        Map<Integer, BigDecimal> map = new HashMap<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SUM_NET_BY_MONTH)) {
            ps.setInt(1, year);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    map.put(rs.getInt("m"), rs.getBigDecimal("total") != null ? rs.getBigDecimal("total") : BigDecimal.ZERO);
                }
            }
        }
        List<InvoiceMonthTotal> out = new ArrayList<>(12);
        for (int m = 1; m <= 12; m++) {
            out.add(new InvoiceMonthTotal(m, map.getOrDefault(m, BigDecimal.ZERO)));
        }
        return out;
    }

    @Override
    public List<Invoice> searchInvoices(String keyword, LocalDate fromIssueDate, LocalDate toIssueDate, int limit) throws SQLException {
        int cap = Math.max(1, Math.min(limit, 500));
        StringBuilder sql = new StringBuilder("""
                SELECT TOP (?) invoiceId, issueDate, shiftRecordId, reservationId, paymentDate, promoCode,
                       totalRoomCharge, totalServiceCharge, totalSurcharge, totalDiscount,
                       totalDepositCollected, totalRefunded, netPayableAmount, paymentMethod, remarks
                FROM Invoice
                WHERE 1 = 1
                """);
        List<Object> params = new ArrayList<>();
        params.add(cap);
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (invoiceId LIKE ? OR reservationId LIKE ?) ");
            String p = "%" + keyword.trim() + "%";
            params.add(p);
            params.add(p);
        }
        if (fromIssueDate != null) {
            sql.append(" AND issueDate >= ? ");
            params.add(Timestamp.valueOf(fromIssueDate.atStartOfDay()));
        }
        if (toIssueDate != null) {
            sql.append(" AND issueDate < ? ");
            params.add(Timestamp.valueOf(toIssueDate.plusDays(1).atStartOfDay()));
        }
        sql.append(" ORDER BY issueDate DESC");
        List<Invoice> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                Object o = params.get(i);
                if (o instanceof Integer in) {
                    ps.setInt(i + 1, in);
                } else if (o instanceof Timestamp ts) {
                    ps.setTimestamp(i + 1, ts);
                } else {
                    ps.setString(i + 1, (String) o);
                }
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapInvoice(rs));
                }
            }
        }
        return list;
    }

    @Override
    public List<Invoice> searchInvoicesByPaymentDate(String invoiceId, LocalDate fromPaymentDate, LocalDate toPaymentDate, int limit) throws SQLException {
        int cap = Math.max(1, Math.min(limit, 500));
        StringBuilder sql = new StringBuilder("""
                SELECT TOP (?) invoiceId, issueDate, shiftRecordId, reservationId, paymentDate, promoCode,
                       totalRoomCharge, totalServiceCharge, totalSurcharge, totalDiscount,
                       totalDepositCollected, totalRefunded, netPayableAmount, paymentMethod, remarks
                FROM Invoice
                WHERE 1 = 1
                """);
        List<Object> params = new ArrayList<>();
        params.add(cap);
        if (invoiceId != null && !invoiceId.isBlank()) {
            sql.append(" AND invoiceId LIKE ? ");
            params.add("%" + invoiceId.trim() + "%");
        }
        if (fromPaymentDate != null) {
            sql.append(" AND paymentDate >= ? ");
            params.add(Timestamp.valueOf(fromPaymentDate.atStartOfDay()));
        }
        if (toPaymentDate != null) {
            sql.append(" AND paymentDate < ? ");
            params.add(Timestamp.valueOf(toPaymentDate.plusDays(1).atStartOfDay()));
        }
        sql.append(" ORDER BY paymentDate DESC, issueDate DESC");
        List<Invoice> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                Object o = params.get(i);
                if (o instanceof Integer in) {
                    ps.setInt(i + 1, in);
                } else if (o instanceof Timestamp ts) {
                    ps.setTimestamp(i + 1, ts);
                } else {
                    ps.setString(i + 1, (String) o);
                }
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapInvoice(rs));
                }
            }
        }
        return list;
    }

    @Override
    public boolean existsForReservation(String reservationId) throws SQLException {
        return findInvoiceIdByReservation(reservationId).isPresent();
    }

    private static final String SELECT_ID_BY_RESERVATION = """
            SELECT TOP (1) invoiceId FROM Invoice WHERE reservationId = ? ORDER BY issueDate DESC
            """;

    @Override
    public Optional<String> findInvoiceIdByReservation(String reservationId) throws SQLException {
        if (reservationId == null || reservationId.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_ID_BY_RESERVATION)) {
            ps.setString(1, reservationId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String id = rs.getString("invoiceId");
                    return id != null && !id.isBlank() ? Optional.of(id.trim()) : Optional.empty();
                }
            }
        }
        return Optional.empty();
    }

    private static final String ADD_CANCELLATION_RETENTION_TOTALS = """
            UPDATE Invoice
            SET totalRoomCharge = totalRoomCharge + ?,
                totalDepositCollected = totalDepositCollected + ?,
                totalRefunded = totalRefunded + ?,
                netPayableAmount = netPayableAmount + ?,
                paymentDate = COALESCE(paymentDate, CURRENT_TIMESTAMP)
            WHERE invoiceId = ?
            """;

    @Override
    public void addCancellationRetentionTotals(String invoiceId,
                                               BigDecimal roomChargeDelta,
                                               BigDecimal depositDelta,
                                               BigDecimal refundedDelta,
                                               BigDecimal netPayableDelta) throws SQLException {
        if (invoiceId == null || invoiceId.isBlank()) {
            return;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(ADD_CANCELLATION_RETENTION_TOTALS)) {
            ps.setBigDecimal(1, nz(roomChargeDelta));
            ps.setBigDecimal(2, nz(depositDelta));
            ps.setBigDecimal(3, nz(refundedDelta));
            ps.setBigDecimal(4, nz(netPayableDelta));
            ps.setString(5, invoiceId.trim());
            ps.executeUpdate();
        }
    }

    private static final String UPDATE_PAYMENT_SNAPSHOT = """
            UPDATE Invoice
            SET paymentDate = ?,
                promoCode = ?,
                totalRoomCharge = ?,
                totalServiceCharge = ?,
                totalSurcharge = ?,
                totalDiscount = ?,
                totalDepositCollected = ?,
                totalRefunded = ?,
                netPayableAmount = ?,
                paymentMethod = ?,
                remarks = ?
            WHERE invoiceId = ?
            """;

    @Override
    public void updatePaymentSnapshot(String invoiceId,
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
                                      String remarks) throws SQLException {
        if (invoiceId == null || invoiceId.isBlank()) {
            return;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE_PAYMENT_SNAPSHOT)) {
            ps.setTimestamp(1, paymentDate != null ? Timestamp.valueOf(paymentDate) : null);
            ps.setString(2, promoCode);
            ps.setBigDecimal(3, nz(totalRoomCharge));
            ps.setBigDecimal(4, nz(totalServiceCharge));
            ps.setBigDecimal(5, nz(totalSurcharge));
            ps.setBigDecimal(6, nz(totalDiscount));
            ps.setBigDecimal(7, nz(totalDepositCollected));
            ps.setBigDecimal(8, nz(totalRefunded));
            ps.setBigDecimal(9, nz(netPayableAmount));
            ps.setBoolean(10, bankTransfer);
            ps.setString(11, remarks);
            ps.setString(12, invoiceId.trim());
            ps.executeUpdate();
        }
    }

    private static final String SUM_NET_BY_DAY = """
            SELECT CAST(issueDate AS DATE) AS d, SUM(netPayableAmount) AS amt
            FROM Invoice
            WHERE CAST(issueDate AS DATE) >= ? AND CAST(issueDate AS DATE) <= ?
            GROUP BY CAST(issueDate AS DATE)
            ORDER BY d
            """;

    private static final String SUM_NET_BY_STAFF = """
            SELECT s.fullName AS label, SUM(i.netPayableAmount) AS amt
            FROM Invoice i
            INNER JOIN ShiftRecord sr ON sr.recordId = i.shiftRecordId
            INNER JOIN Staff s ON s.staffId = sr.staffId
            WHERE CAST(i.issueDate AS DATE) >= ? AND CAST(i.issueDate AS DATE) <= ?
            GROUP BY s.staffId, s.fullName
            ORDER BY SUM(i.netPayableAmount) DESC
            """;

    private static final String SUM_NET_BY_STAFF_SHIFT = """
            SELECT (s.fullName + N' — Ca ' + sh.shiftId + N' (' + LEFT(CONVERT(VARCHAR(5), sh.startTime, 108), 5)
                + N'–' + LEFT(CONVERT(VARCHAR(5), sh.endTime, 108), 5) + N')') AS label,
                SUM(i.netPayableAmount) AS amt
            FROM Invoice i
            INNER JOIN ShiftRecord sr ON sr.recordId = i.shiftRecordId
            INNER JOIN Staff s ON s.staffId = sr.staffId
            INNER JOIN Shift sh ON sh.shiftId = sr.shiftId
            WHERE CAST(i.issueDate AS DATE) >= ? AND CAST(i.issueDate AS DATE) <= ?
            GROUP BY s.staffId, s.fullName, sh.shiftId, sh.startTime, sh.endTime
            ORDER BY SUM(i.netPayableAmount) DESC
            """;

    @Override
    public List<DateAmountRow> sumNetPayableByIssueDate(LocalDate fromInclusive, LocalDate toInclusive) throws SQLException {
        if (fromInclusive == null || toInclusive == null) {
            return List.of();
        }
        List<DateAmountRow> out = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SUM_NET_BY_DAY)) {
            ps.setDate(1, java.sql.Date.valueOf(fromInclusive));
            ps.setDate(2, java.sql.Date.valueOf(toInclusive));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    java.sql.Date d = rs.getDate("d");
                    LocalDate ld = d != null ? d.toLocalDate() : null;
                    if (ld != null) {
                        out.add(new DateAmountRow(ld, nz(rs.getBigDecimal("amt"))));
                    }
                }
            }
        }
        return out;
    }

    @Override
    public List<NamedAmountRow> sumNetPayableByStaff(LocalDate fromInclusive, LocalDate toInclusive) throws SQLException {
        if (fromInclusive == null || toInclusive == null) {
            return List.of();
        }
        List<NamedAmountRow> out = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SUM_NET_BY_STAFF)) {
            ps.setDate(1, java.sql.Date.valueOf(fromInclusive));
            ps.setDate(2, java.sql.Date.valueOf(toInclusive));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new NamedAmountRow(rs.getString("label"), nz(rs.getBigDecimal("amt"))));
                }
            }
        }
        return out;
    }

    @Override
    public List<NamedAmountRow> sumNetPayableByStaffShift(LocalDate fromInclusive, LocalDate toInclusive) throws SQLException {
        if (fromInclusive == null || toInclusive == null) {
            return List.of();
        }
        List<NamedAmountRow> out = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SUM_NET_BY_STAFF_SHIFT)) {
            ps.setDate(1, java.sql.Date.valueOf(fromInclusive));
            ps.setDate(2, java.sql.Date.valueOf(toInclusive));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new NamedAmountRow(rs.getString("label"), nz(rs.getBigDecimal("amt"))));
                }
            }
        }
        return out;
    }
}
