package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IDocumentLookupDAO;
import com.levitim.dto.document.DocumentDepositReceiptRow;
import com.levitim.dto.document.DocumentRefundReceiptRow;
import com.levitim.dto.document.DocumentReservationLookupRow;
import com.levitim.dto.document.DocumentRoomChangeRow;
import com.levitim.dto.document.DocumentStayExtensionRow;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class DocumentLookupDAO implements IDocumentLookupDAO {

    private static String norm(String raw) {
        return raw == null ? "" : raw.trim();
    }

    private static String likePat(String raw) {
        String n = norm(raw);
        return n.isEmpty() ? "" : "%" + n + "%";
    }

    private static LocalDateTime toLdt(Timestamp t) {
        return t != null ? t.toLocalDateTime() : null;
    }

    @Override
    public List<DocumentReservationLookupRow> searchReservations(
            String reservationIdContains,
            String bookingTypeOrBlank,
            String statusOrBlank,
            LocalDate fromDateOrNull,
            LocalDate toDateOrNull
    ) throws SQLException {
        String idQ = norm(reservationIdContains);
        String idLike = likePat(reservationIdContains);
        String bt = norm(bookingTypeOrBlank);
        String st = norm(statusOrBlank);
        boolean useFrom = fromDateOrNull != null;
        boolean useTo = toDateOrNull != null;
        String sql = """
                SELECT TOP 400
                    r.reservationId, r.bookingDate, r.bookingType, r.statusReservation,
                    r.expectedCheckIn, r.expectedCheckOut, r.adultCount, r.staffId
                FROM Reservation r
                WHERE (? = '' OR r.reservationId LIKE ?)
                  AND (? = '' OR r.bookingType = ?)
                  AND (? = '' OR r.statusReservation = ?)
                  AND (? = 0 OR CAST(r.bookingDate AS DATE) >= ?)
                  AND (? = 0 OR CAST(r.bookingDate AS DATE) <= ?)
                ORDER BY r.bookingDate DESC
                """;
        List<DocumentReservationLookupRow> out = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            ps.setString(i++, idQ);
            ps.setString(i++, idLike);
            ps.setString(i++, bt);
            ps.setString(i++, bt);
            ps.setString(i++, st);
            ps.setString(i++, st);
            ps.setInt(i++, useFrom ? 1 : 0);
            if (useFrom) {
                ps.setDate(i++, Date.valueOf(fromDateOrNull));
            } else {
                ps.setDate(i++, null);
            }
            ps.setInt(i++, useTo ? 1 : 0);
            if (useTo) {
                ps.setDate(i++, Date.valueOf(toDateOrNull));
            } else {
                ps.setDate(i++, null);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new DocumentReservationLookupRow(
                            rs.getString("reservationId"),
                            toLdt(rs.getTimestamp("bookingDate")),
                            rs.getString("bookingType"),
                            rs.getString("statusReservation"),
                            toLdt(rs.getTimestamp("expectedCheckIn")),
                            toLdt(rs.getTimestamp("expectedCheckOut")),
                            rs.getObject("adultCount") != null ? rs.getInt("adultCount") : null,
                            rs.getString("staffId")
                    ));
                }
            }
        }
        return out;
    }

    @Override
    public List<DocumentDepositReceiptRow> searchDepositReceipts(
            String anyCodeContains,
            LocalDate fromDateOrNull,
            LocalDate toDateOrNull
    ) throws SQLException {
        String q = norm(anyCodeContains);
        String like = likePat(anyCodeContains);
        boolean useFrom = fromDateOrNull != null;
        boolean useTo = toDateOrNull != null;
        String sql = """
                SELECT TOP 400
                    dr.receiptId, dr.reservationDetailId, rd.reservationId,
                    dr.depositAmount, dr.paymentTime, dr.paymentMethod, dr.staffId
                FROM DepositReceipt dr
                INNER JOIN ReservationDetail rd ON rd.detailId = dr.reservationDetailId
                WHERE (? = '' OR dr.receiptId LIKE ? OR dr.reservationDetailId LIKE ? OR rd.reservationId LIKE ?)
                  AND (? = 0 OR CAST(dr.paymentTime AS DATE) >= ?)
                  AND (? = 0 OR CAST(dr.paymentTime AS DATE) <= ?)
                ORDER BY dr.paymentTime DESC
                """;
        List<DocumentDepositReceiptRow> out = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            ps.setString(i++, q);
            ps.setString(i++, like);
            ps.setString(i++, like);
            ps.setString(i++, like);
            ps.setInt(i++, useFrom ? 1 : 0);
            if (useFrom) {
                ps.setDate(i++, Date.valueOf(fromDateOrNull));
            } else {
                ps.setDate(i++, null);
            }
            ps.setInt(i++, useTo ? 1 : 0);
            if (useTo) {
                ps.setDate(i++, Date.valueOf(toDateOrNull));
            } else {
                ps.setDate(i++, null);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    boolean bank = rs.getBoolean("paymentMethod");
                    out.add(new DocumentDepositReceiptRow(
                            rs.getString("receiptId"),
                            rs.getString("reservationDetailId"),
                            rs.getString("reservationId"),
                            rs.getBigDecimal("depositAmount"),
                            toLdt(rs.getTimestamp("paymentTime")),
                            bank ? "Chuyển khoản" : "Tiền mặt",
                            rs.getString("staffId")
                    ));
                }
            }
        }
        return out;
    }

    @Override
    public List<DocumentRoomChangeRow> searchRoomChanges(
            String anyCodeContains,
            LocalDate fromDateOrNull,
            LocalDate toDateOrNull
    ) throws SQLException {
        String q = norm(anyCodeContains);
        String like = likePat(anyCodeContains);
        boolean useFrom = fromDateOrNull != null;
        boolean useTo = toDateOrNull != null;
        String sql = """
                SELECT TOP 400
                    rc.recordId, rc.reservationDetailId, rd.reservationId,
                    rc.oldRoomId, rc.newRoomId, rc.oldUnitPrice, rc.newUnitPrice,
                    rc.createdAt, rc.staffId
                FROM RoomChangeRecord rc
                INNER JOIN ReservationDetail rd ON rd.detailId = rc.reservationDetailId
                WHERE (? = '' OR rc.recordId LIKE ? OR rc.reservationDetailId LIKE ? OR rd.reservationId LIKE ?
                       OR rc.oldRoomId LIKE ? OR rc.newRoomId LIKE ?)
                  AND (? = 0 OR CAST(rc.createdAt AS DATE) >= ?)
                  AND (? = 0 OR CAST(rc.createdAt AS DATE) <= ?)
                ORDER BY rc.createdAt DESC
                """;
        List<DocumentRoomChangeRow> out = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            ps.setString(i++, q);
            ps.setString(i++, like);
            ps.setString(i++, like);
            ps.setString(i++, like);
            ps.setString(i++, like);
            ps.setString(i++, like);
            ps.setInt(i++, useFrom ? 1 : 0);
            if (useFrom) {
                ps.setDate(i++, Date.valueOf(fromDateOrNull));
            } else {
                ps.setDate(i++, null);
            }
            ps.setInt(i++, useTo ? 1 : 0);
            if (useTo) {
                ps.setDate(i++, Date.valueOf(toDateOrNull));
            } else {
                ps.setDate(i++, null);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new DocumentRoomChangeRow(
                            rs.getString("recordId"),
                            rs.getString("reservationDetailId"),
                            rs.getString("reservationId"),
                            rs.getString("oldRoomId"),
                            rs.getString("newRoomId"),
                            rs.getBigDecimal("oldUnitPrice"),
                            rs.getBigDecimal("newUnitPrice"),
                            toLdt(rs.getTimestamp("createdAt")),
                            rs.getString("staffId")
                    ));
                }
            }
        }
        return out;
    }

    @Override
    public List<DocumentStayExtensionRow> searchStayExtensions(
            String anyCodeContains,
            LocalDate fromDateOrNull,
            LocalDate toDateOrNull
    ) throws SQLException {
        String q = norm(anyCodeContains);
        String like = likePat(anyCodeContains);
        boolean useFrom = fromDateOrNull != null;
        boolean useTo = toDateOrNull != null;
        String sql = """
                SELECT TOP 400
                    e.extensionId, e.reservationDetailId, rd.reservationId,
                    e.oldCheckOutTime, e.newCheckOutTime, e.oldPrice, e.newPrice,
                    e.createdAt, e.createdByStaffId
                FROM StayExtension e
                INNER JOIN ReservationDetail rd ON rd.detailId = e.reservationDetailId
                WHERE (? = '' OR e.extensionId LIKE ? OR e.reservationDetailId LIKE ? OR rd.reservationId LIKE ?)
                  AND (? = 0 OR CAST(e.createdAt AS DATE) >= ?)
                  AND (? = 0 OR CAST(e.createdAt AS DATE) <= ?)
                ORDER BY e.createdAt DESC
                """;
        List<DocumentStayExtensionRow> out = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            ps.setString(i++, q);
            ps.setString(i++, like);
            ps.setString(i++, like);
            ps.setString(i++, like);
            ps.setInt(i++, useFrom ? 1 : 0);
            if (useFrom) {
                ps.setDate(i++, Date.valueOf(fromDateOrNull));
            } else {
                ps.setDate(i++, null);
            }
            ps.setInt(i++, useTo ? 1 : 0);
            if (useTo) {
                ps.setDate(i++, Date.valueOf(toDateOrNull));
            } else {
                ps.setDate(i++, null);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new DocumentStayExtensionRow(
                            rs.getString("extensionId"),
                            rs.getString("reservationDetailId"),
                            rs.getString("reservationId"),
                            toLdt(rs.getTimestamp("oldCheckOutTime")),
                            toLdt(rs.getTimestamp("newCheckOutTime")),
                            rs.getBigDecimal("oldPrice"),
                            rs.getBigDecimal("newPrice"),
                            toLdt(rs.getTimestamp("createdAt")),
                            rs.getString("createdByStaffId")
                    ));
                }
            }
        }
        return out;
    }

    @Override
    public List<DocumentRefundReceiptRow> searchRefundReceipts(
            String anyCodeContains,
            LocalDate fromDateOrNull,
            LocalDate toDateOrNull
    ) throws SQLException {
        String q = norm(anyCodeContains);
        String like = likePat(anyCodeContains);
        boolean useFrom = fromDateOrNull != null;
        boolean useTo = toDateOrNull != null;
        String sql = """
                SELECT TOP 400
                    rr.refundId, rr.receiptId, dr.reservationDetailId, rd.reservationId,
                    rr.refundAmount, rr.refundDate, rr.refundMethod, rr.staffId
                FROM RefundReceipt rr
                INNER JOIN DepositReceipt dr ON dr.receiptId = rr.receiptId
                INNER JOIN ReservationDetail rd ON rd.detailId = dr.reservationDetailId
                WHERE (? = '' OR rr.refundId LIKE ? OR rr.receiptId LIKE ? OR dr.reservationDetailId LIKE ?
                       OR rd.reservationId LIKE ?)
                  AND (? = 0 OR CAST(rr.refundDate AS DATE) >= ?)
                  AND (? = 0 OR CAST(rr.refundDate AS DATE) <= ?)
                ORDER BY rr.refundDate DESC
                """;
        List<DocumentRefundReceiptRow> out = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            ps.setString(i++, q);
            ps.setString(i++, like);
            ps.setString(i++, like);
            ps.setString(i++, like);
            ps.setString(i++, like);
            ps.setInt(i++, useFrom ? 1 : 0);
            if (useFrom) {
                ps.setDate(i++, Date.valueOf(fromDateOrNull));
            } else {
                ps.setDate(i++, null);
            }
            ps.setInt(i++, useTo ? 1 : 0);
            if (useTo) {
                ps.setDate(i++, Date.valueOf(toDateOrNull));
            } else {
                ps.setDate(i++, null);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    boolean bank = rs.getBoolean("refundMethod");
                    out.add(new DocumentRefundReceiptRow(
                            rs.getString("refundId"),
                            rs.getString("receiptId"),
                            rs.getString("reservationDetailId"),
                            rs.getString("reservationId"),
                            nz(rs.getBigDecimal("refundAmount")),
                            toLdt(rs.getTimestamp("refundDate")),
                            bank ? "Chuyển khoản" : "Tiền mặt",
                            rs.getString("staffId")
                    ));
                }
            }
        }
        return out;
    }

    private static BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }
}
