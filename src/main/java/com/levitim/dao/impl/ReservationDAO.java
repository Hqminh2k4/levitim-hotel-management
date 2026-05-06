package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IReservationDAO;
import com.levitim.entities.Reservation;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

public class ReservationDAO implements IReservationDAO {

    private static final String SELECT_BY_ID = """
            SELECT reservationId, bookingDate, staffId, expectedCheckIn, expectedCheckOut,
                   adultCount, remarks, bookingType, statusReservation
            FROM Reservation
            WHERE reservationId = ?
            """;

    private static final String UPDATE_STATUS = """
            UPDATE Reservation
            SET statusReservation = ?
            WHERE reservationId = ?
            """;

    private static final String INSERT = """
            INSERT INTO Reservation (reservationId, staffId, expectedCheckIn, expectedCheckOut, adultCount, remarks, bookingType, statusReservation)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String UPDATE_EXPECTED_CHECKOUT = """
            UPDATE Reservation
            SET expectedCheckOut = ?
            WHERE reservationId = ?
            """;

    @Override
    public Optional<Reservation> findById(String reservationId) throws SQLException {
        if (reservationId == null || reservationId.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BY_ID)) {
            ps.setString(1, reservationId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Reservation r = new Reservation();
                r.setReservationId(rs.getString("reservationId"));
                r.setBookingDate(toLocalDateTime(rs.getTimestamp("bookingDate")));
                r.setStaffId(rs.getString("staffId"));
                r.setExpectedCheckIn(toLocalDateTime(rs.getTimestamp("expectedCheckIn")));
                r.setExpectedCheckOut(toLocalDateTime(rs.getTimestamp("expectedCheckOut")));
                r.setAdultCount(rs.getObject("adultCount") != null ? rs.getInt("adultCount") : null);
                r.setRemarks(rs.getString("remarks"));
                r.setBookingType(rs.getString("bookingType"));
                r.setStatusReservation(rs.getString("statusReservation"));
                return Optional.of(r);
            }
        }
    }

    @Override
    public int updateStatusReservation(String reservationId, String statusReservation) throws SQLException {
        if (reservationId == null || reservationId.isBlank()) {
            return 0;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE_STATUS)) {
            ps.setString(1, statusReservation);
            ps.setString(2, reservationId.trim());
            return ps.executeUpdate();
        }
    }

    @Override
    public int updateExpectedCheckOut(String reservationId, LocalDateTime expectedCheckOut) throws SQLException {
        if (reservationId == null || reservationId.isBlank() || expectedCheckOut == null) {
            return 0;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE_EXPECTED_CHECKOUT)) {
            ps.setTimestamp(1, Timestamp.valueOf(expectedCheckOut));
            ps.setString(2, reservationId.trim());
            return ps.executeUpdate();
        }
    }

    @Override
    public void insertReservation(Reservation reservation) throws SQLException {
        Objects.requireNonNull(reservation);
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setString(1, reservation.getReservationId());
            ps.setString(2, reservation.getStaffId());
            ps.setTimestamp(3, Timestamp.valueOf(reservation.getExpectedCheckIn()));
            ps.setTimestamp(4, Timestamp.valueOf(reservation.getExpectedCheckOut()));
            ps.setInt(5, reservation.getAdultCount() != null ? reservation.getAdultCount() : 1);
            ps.setString(6, reservation.getRemarks());
            ps.setString(7, reservation.getBookingType());
            ps.setString(8, reservation.getStatusReservation() != null ? reservation.getStatusReservation() : "Pending");
            ps.executeUpdate();
        }
    }

    private static LocalDateTime toLocalDateTime(Timestamp ts) {
        return ts != null ? ts.toLocalDateTime() : null;
    }
}
