package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IRefundReceiptDAO;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;

public class RefundReceiptDAO implements IRefundReceiptDAO {

    private static final String SUM_FOR_DETAIL = """
            SELECT COALESCE(SUM(rr.refundAmount), 0) AS t
            FROM RefundReceipt rr
            INNER JOIN DepositReceipt dr ON dr.receiptId = rr.receiptId
            WHERE dr.reservationDetailId = ?
            """;

    private static final String SUM_FOR_RESERVATION = """
            SELECT COALESCE(SUM(rr.refundAmount), 0) AS t
            FROM RefundReceipt rr
            INNER JOIN DepositReceipt dr ON dr.receiptId = rr.receiptId
            INNER JOIN ReservationDetail rd ON rd.detailId = dr.reservationDetailId
            WHERE rd.reservationId = ?
            """;

    private static final String INSERT = """
            INSERT INTO RefundReceipt (refundId, staffId, shiftRecordId, receiptId, refundAmount, refundDate, refundMethod, remarks)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;

    @Override
    public BigDecimal sumRefundedForReservationDetail(String reservationDetailId) throws SQLException {
        if (reservationDetailId == null || reservationDetailId.isBlank()) {
            return BigDecimal.ZERO;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SUM_FOR_DETAIL)) {
            ps.setString(1, reservationDetailId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getBigDecimal("t");
                }
                return BigDecimal.ZERO;
            }
        }
    }

    @Override
    public BigDecimal sumRefundedForReservation(String reservationId) throws SQLException {
        if (reservationId == null || reservationId.isBlank()) {
            return BigDecimal.ZERO;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SUM_FOR_RESERVATION)) {
            ps.setString(1, reservationId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getBigDecimal("t");
                }
                return BigDecimal.ZERO;
            }
        }
    }

    @Override
    public void insert(String refundId,
                       String staffId,
                       String shiftRecordId,
                       String receiptId,
                       BigDecimal refundAmount,
                       LocalDateTime refundDate,
                       boolean bankTransfer,
                       String remarks) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setString(1, refundId.trim());
            ps.setString(2, staffId.trim());
            ps.setString(3, shiftRecordId.trim());
            ps.setString(4, receiptId.trim());
            ps.setBigDecimal(5, refundAmount);
            ps.setTimestamp(6, Timestamp.valueOf(refundDate != null ? refundDate : LocalDateTime.now()));
            ps.setBoolean(7, bankTransfer);
            if (remarks == null || remarks.isBlank()) {
                ps.setNull(8, Types.NVARCHAR);
            } else {
                ps.setString(8, remarks.trim());
            }
            ps.executeUpdate();
        }
    }
}
