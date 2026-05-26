package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IDepositReceiptDAO;
import com.levitim.dto.booking.DepositReceiptSlice;
import com.levitim.dto.booking.PendingDepositRowDto;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class DepositReceiptDAO implements IDepositReceiptDAO {

    private static final String SELECT_BOOKING_LINES = """
            SELECT rd.detailId,
                   rd.reservationId,
                   rd.roomId,
                   rm.roomName,
                   r.bookingType,
                   r.bookingDate,
                   rd.statusRD,
                   rd.actualRentalPrice,
                   rd.rentalType,
                   r.expectedCheckIn,
                   r.expectedCheckOut,
                   rep.representativeGuestName,
                   rep.representativeGuestPhone,
                   COALESCE(SUM(dr.depositAmount), 0) AS totalDepositCollected
            FROM ReservationDetail rd
            INNER JOIN Reservation r ON r.reservationId = rd.reservationId
            LEFT JOIN Room rm ON rm.roomId = rd.roomId
            OUTER APPLY (
                SELECT TOP (1)
                       g.fullName AS representativeGuestName,
                       g.phone AS representativeGuestPhone
                FROM GuestDetail gd
                INNER JOIN Guest g ON g.guestId = gd.guestId
                WHERE gd.reservationId = rd.reservationId
                ORDER BY CASE WHEN gd.guestRole = 'LEADER' THEN 0 ELSE 1 END,
                         CASE WHEN gd.detailId = rd.detailId OR gd.detailId IS NULL THEN 0 ELSE 1 END,
                         gd.guestDetailId
            ) rep
            LEFT JOIN DepositReceipt dr ON dr.reservationDetailId = rd.detailId
            WHERE rd.statusRD <> 'Cancelled'
              AND r.statusReservation <> 'Cancelled'
              AND (
                    rd.statusRD IN ('Pending', 'CheckedIn', 'CheckingOut', 'NoShow')
                 OR (rd.statusRD = 'CheckedOut'
                     AND r.expectedCheckOut >= DATEADD(DAY, -120, CAST(GETDATE() AS DATE)))
                  )
            GROUP BY rd.detailId, rd.reservationId, rd.roomId, rm.roomName, r.bookingType, r.bookingDate, rd.statusRD, rd.actualRentalPrice, rd.rentalType, r.expectedCheckIn, r.expectedCheckOut, rep.representativeGuestName, rep.representativeGuestPhone
            ORDER BY rd.roomId ASC, rd.detailId ASC
            OFFSET 0 ROWS FETCH NEXT 1000 ROWS ONLY
            """;

    private static final String INSERT_DEPOSIT_RECEIPT = """
            INSERT INTO DepositReceipt (receiptId, staffId, shiftRecordId, reservationDetailId, depositAmount, paymentTime, paymentMethod, remarks)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String RESERVATION_PAYMENT_READY = """
            SELECT
                COALESCE(SUM(CASE WHEN statusRD <> 'Cancelled' THEN 1 ELSE 0 END), 0) AS nActive,
                COALESCE(SUM(CASE
                    WHEN statusRD <> 'Cancelled'
                     AND statusRD NOT IN ('CheckedOut', 'NoShow')
                    THEN 1 ELSE 0 END), 0) AS nNotTerminal
            FROM ReservationDetail
            WHERE reservationId = ?
            """;

    @Override
    public List<PendingDepositRowDto> findPendingDepositRows() throws SQLException {
        List<PendingDepositRowDto> rows = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BOOKING_LINES);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new PendingDepositRowDto(
                        rs.getString("detailId"),
                        rs.getString("reservationId"),
                        rs.getString("roomId"),
                        rs.getString("bookingType"),
                        rs.getString("statusRD"),
                        rs.getBigDecimal("actualRentalPrice"),
                        rs.getObject("rentalType") != null ? rs.getBoolean("rentalType") : null,
                        rs.getBigDecimal("totalDepositCollected"),
                        toLocalDateTime(rs.getTimestamp("bookingDate")),
                        toLocalDateTime(rs.getTimestamp("expectedCheckIn")),
                        toLocalDateTime(rs.getTimestamp("expectedCheckOut")),
                        rs.getString("roomName"),
                        rs.getString("representativeGuestName"),
                        rs.getString("representativeGuestPhone")
                ));
            }
        }
        return rows;
    }

    @Override
    public boolean isReservationReadyForPayment(String reservationId) throws SQLException {
        if (reservationId == null || reservationId.isBlank()) {
            return false;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(RESERVATION_PAYMENT_READY)) {
            ps.setString(1, reservationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return false;
                }
                int nActive = rs.getInt("nActive");
                int nNotTerminal = rs.getInt("nNotTerminal");
                return nActive > 0 && nNotTerminal == 0;
            }
        }
    }

    @Override
    public void insertDepositReceipt(String receiptId,
                                     String staffId,
                                     String shiftRecordId,
                                     String reservationDetailId,
                                     BigDecimal depositAmount,
                                     boolean bankTransfer,
                                     String remarks,
                                     LocalDateTime paymentTime) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT_DEPOSIT_RECEIPT)) {
            ps.setString(1, receiptId);
            ps.setString(2, staffId);
            ps.setString(3, shiftRecordId);
            ps.setString(4, reservationDetailId);
            ps.setBigDecimal(5, depositAmount);
            ps.setTimestamp(6, Timestamp.valueOf(paymentTime != null ? paymentTime : LocalDateTime.now()));
            ps.setBoolean(7, bankTransfer);
            ps.setString(8, remarks);
            ps.executeUpdate();
        }
    }

    private static final String SUM_DEPOSIT_FOR_RESERVATION = """
            SELECT COALESCE(SUM(dr.depositAmount), 0) AS totalDep
            FROM DepositReceipt dr
            INNER JOIN ReservationDetail rd ON rd.detailId = dr.reservationDetailId
            WHERE rd.reservationId = ?
            """;

    private static final String SUM_DEPOSIT_FOR_DETAIL = """
            SELECT COALESCE(SUM(depositAmount), 0) AS totalDep
            FROM DepositReceipt
            WHERE reservationDetailId = ?
            """;

    private static final String LIST_SLICES_FOR_DETAIL = """
            SELECT receiptId, depositAmount, paymentMethod
            FROM DepositReceipt
            WHERE reservationDetailId = ?
            ORDER BY paymentTime ASC, receiptId ASC
            """;

    @Override
    public BigDecimal sumDepositAmountForReservation(String reservationId) throws SQLException {
        if (reservationId == null || reservationId.isBlank()) {
            return BigDecimal.ZERO;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SUM_DEPOSIT_FOR_RESERVATION)) {
            ps.setString(1, reservationId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getBigDecimal("totalDep");
                }
                return BigDecimal.ZERO;
            }
        }
    }

    @Override
    public BigDecimal sumDepositAmountForDetail(String reservationDetailId) throws SQLException {
        if (reservationDetailId == null || reservationDetailId.isBlank()) {
            return BigDecimal.ZERO;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SUM_DEPOSIT_FOR_DETAIL)) {
            ps.setString(1, reservationDetailId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getBigDecimal("totalDep");
                }
                return BigDecimal.ZERO;
            }
        }
    }

    @Override
    public List<DepositReceiptSlice> listDepositReceiptsForDetail(String reservationDetailId) throws SQLException {
        List<DepositReceiptSlice> out = new ArrayList<>();
        if (reservationDetailId == null || reservationDetailId.isBlank()) {
            return out;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(LIST_SLICES_FOR_DETAIL)) {
            ps.setString(1, reservationDetailId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new DepositReceiptSlice(
                            rs.getString("receiptId"),
                            rs.getBigDecimal("depositAmount"),
                            rs.getBoolean("paymentMethod")
                    ));
                }
            }
        }
        return out;
    }

    private static LocalDateTime toLocalDateTime(Timestamp ts) {
        return ts != null ? ts.toLocalDateTime() : null;
    }
}
