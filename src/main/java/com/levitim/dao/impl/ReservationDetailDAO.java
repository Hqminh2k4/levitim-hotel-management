package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IReservationDetailDAO;
import com.levitim.dto.dashboard.DashboardCheckInRow;
import com.levitim.entities.ReservationDetail;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class ReservationDetailDAO implements IReservationDetailDAO {

    private static final String SELECT_BY_DETAIL_ID = """
            SELECT detailId, reservationId, roomId, actualRentalPrice, rentalType, statusRD,
                   actualCheckInTime, actualCheckOutTime
            FROM ReservationDetail
            WHERE detailId = ?
            """;

    private static final String SELECT_BY_RESERVATION = """
            SELECT detailId, reservationId, roomId, actualRentalPrice, rentalType, statusRD,
                   actualCheckInTime, actualCheckOutTime
            FROM ReservationDetail
            WHERE reservationId = ?
            ORDER BY detailId
            """;

    private static final String UPDATE_STATUS_RD = """
            UPDATE ReservationDetail
            SET statusRD = ?
            WHERE detailId = ?
            """;

    private static final String UPDATE_CHECK_IN = """
            UPDATE ReservationDetail
            SET actualCheckInTime = ?, statusRD = ?
            WHERE detailId = ?
            """;

    private static final String UPDATE_CHECK_OUT = """
            UPDATE ReservationDetail
            SET actualCheckOutTime = ?, statusRD = ?
            WHERE detailId = ?
            """;

    private static final String UPDATE_ROOM_PRICE = """
            UPDATE ReservationDetail
            SET roomId = ?, actualRentalPrice = ?
            WHERE detailId = ?
            """;

    private static final String UPDATE_ROOM_PRICE_RENTAL = """
            UPDATE ReservationDetail
            SET roomId = ?, actualRentalPrice = ?, rentalType = ?
            WHERE detailId = ?
            """;

    private static final String INSERT = """
            INSERT INTO ReservationDetail (detailId, reservationId, roomId, actualRentalPrice, rentalType, statusRD)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

    private static final String COUNT_ACTIVE_DETAILS = """
            SELECT COUNT(*) AS c
            FROM ReservationDetail rd
            INNER JOIN Reservation r ON r.reservationId = rd.reservationId
            WHERE rd.statusRD <> 'Cancelled' AND r.statusReservation <> 'Cancelled'
            """;

    private static final String COUNT_ACTIVE_BOOKED_MONTH = """
            SELECT COUNT(*) AS c
            FROM ReservationDetail rd
            INNER JOIN Reservation r ON r.reservationId = rd.reservationId
            WHERE rd.statusRD <> 'Cancelled' AND r.statusReservation <> 'Cancelled'
              AND YEAR(r.bookingDate) = ? AND MONTH(r.bookingDate) = ?
            """;

    private static final String COUNT_ACTIVE_BOOKED_YEAR = """
            SELECT COUNT(*) AS c
            FROM ReservationDetail rd
            INNER JOIN Reservation r ON r.reservationId = rd.reservationId
            WHERE rd.statusRD <> 'Cancelled' AND r.statusReservation <> 'Cancelled'
              AND YEAR(r.bookingDate) = ?
            """;

    private static final String SUM_OCCUPIED_ROOM_NIGHTS_YEAR = """
            DECLARE @fromDate DATE = DATEFROMPARTS(?, 1, 1);
            DECLARE @toDateExclusive DATE = DATEFROMPARTS(? + 1, 1, 1);
            WITH stays AS (
                SELECT
                    CAST(COALESCE(rd.actualCheckInTime, r.expectedCheckIn) AS DATE) AS startDate,
                    CAST(COALESCE(
                        rd.actualCheckOutTime,
                        CASE WHEN rd.statusRD IN ('CheckedIn', 'CheckingOut') THEN GETDATE() ELSE r.expectedCheckOut END,
                        DATEADD(DAY, 1, COALESCE(rd.actualCheckInTime, r.expectedCheckIn))
                    ) AS DATE) AS endDate
                FROM ReservationDetail rd
                INNER JOIN Reservation r ON r.reservationId = rd.reservationId
                WHERE rd.statusRD IN ('CheckedIn', 'CheckingOut', 'CheckedOut')
                  AND r.statusReservation <> 'Cancelled'
                  AND COALESCE(rd.actualCheckInTime, r.expectedCheckIn) IS NOT NULL
            ),
            clipped AS (
                SELECT
                    CASE WHEN startDate < @fromDate THEN @fromDate ELSE startDate END AS clippedStart,
                    CASE WHEN endDate > @toDateExclusive THEN @toDateExclusive ELSE endDate END AS clippedEnd
                FROM stays
                WHERE startDate < @toDateExclusive
                  AND endDate >= @fromDate
            )
            SELECT COALESCE(SUM(
                CASE
                    WHEN DATEDIFF(DAY, clippedStart, clippedEnd) <= 0 THEN 1
                    ELSE DATEDIFF(DAY, clippedStart, clippedEnd)
                END
            ), 0) AS occupiedRoomNights
            FROM clipped
            """;

    private static final String COUNT_CHECKINS_DAY = """
            SELECT COUNT(*) AS c
            FROM ReservationDetail rd
            INNER JOIN Reservation r ON r.reservationId = rd.reservationId
            WHERE rd.statusRD <> 'Cancelled' AND r.statusReservation <> 'Cancelled'
              AND CAST(COALESCE(rd.actualCheckInTime, r.expectedCheckIn) AS DATE) = ?
            """;

    private static final String SELECT_CHECKINS_DAY = """
            SELECT TOP (?)
                   COALESCE(guestPick.fullName, N'Khách') AS fullName,
                   rt.typeName AS typeName,
                   rm.roomName AS roomName,
                   COALESCE(rd.actualCheckInTime, r.expectedCheckIn) AS evt
            FROM ReservationDetail rd
            INNER JOIN Reservation r ON r.reservationId = rd.reservationId
            INNER JOIN Room rm ON rm.roomId = rd.roomId
            INNER JOIN RoomType rt ON rt.roomTypeId = rm.roomTypeId
            OUTER APPLY (
                SELECT TOP 1 g2.fullName AS fullName
                FROM GuestDetail gd
                INNER JOIN Guest g2 ON g2.guestId = gd.guestId
                WHERE gd.detailId = rd.detailId
                ORDER BY CASE WHEN gd.guestRole = 'LEADER' THEN 0 ELSE 1 END, gd.guestDetailId
            ) guestPick
            WHERE rd.statusRD <> 'Cancelled' AND r.statusReservation <> 'Cancelled'
              AND CAST(COALESCE(rd.actualCheckInTime, r.expectedCheckIn) AS DATE) = ?
            ORDER BY evt
            """;

    @Override
    public Optional<ReservationDetail> findByDetailId(String detailId) throws SQLException {
        if (detailId == null || detailId.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BY_DETAIL_ID)) {
            ps.setString(1, detailId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(mapRow(rs));
            }
        }
    }

    @Override
    public List<ReservationDetail> findByReservationId(String reservationId) throws SQLException {
        List<ReservationDetail> list = new ArrayList<>();
        if (reservationId == null || reservationId.isBlank()) {
            return list;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BY_RESERVATION)) {
            ps.setString(1, reservationId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    @Override
    public int updateStatusRD(String detailId, String statusRD) throws SQLException {
        if (detailId == null || detailId.isBlank()) {
            return 0;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE_STATUS_RD)) {
            ps.setString(1, statusRD);
            ps.setString(2, detailId.trim());
            return ps.executeUpdate();
        }
    }

    @Override
    public int updateCheckIn(String detailId, LocalDateTime actualCheckInTime, String statusRD) throws SQLException {
        if (detailId == null || detailId.isBlank()) {
            return 0;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE_CHECK_IN)) {
            ps.setTimestamp(1, actualCheckInTime != null ? Timestamp.valueOf(actualCheckInTime) : null);
            ps.setString(2, statusRD);
            ps.setString(3, detailId.trim());
            return ps.executeUpdate();
        }
    }

    @Override
    public int updateCheckOut(String detailId, LocalDateTime actualCheckOutTime, String statusRD) throws SQLException {
        if (detailId == null || detailId.isBlank()) {
            return 0;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE_CHECK_OUT)) {
            ps.setTimestamp(1, actualCheckOutTime != null ? Timestamp.valueOf(actualCheckOutTime) : null);
            ps.setString(2, statusRD);
            ps.setString(3, detailId.trim());
            return ps.executeUpdate();
        }
    }

    @Override
    public int updateRoomAndPrice(String detailId,
                                  String newRoomId,
                                  BigDecimal newActualRentalPrice,
                                  Boolean rentalType) throws SQLException {
        if (detailId == null || detailId.isBlank()) {
            return 0;
        }
        if (rentalType == null) {
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(UPDATE_ROOM_PRICE)) {
                ps.setString(1, newRoomId);
                ps.setBigDecimal(2, newActualRentalPrice);
                ps.setString(3, detailId.trim());
                return ps.executeUpdate();
            }
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE_ROOM_PRICE_RENTAL)) {
            ps.setString(1, newRoomId);
            ps.setBigDecimal(2, newActualRentalPrice);
            ps.setBoolean(3, rentalType);
            ps.setString(4, detailId.trim());
            return ps.executeUpdate();
        }
    }

    @Override
    public void insertDetail(ReservationDetail detail) throws SQLException {
        Objects.requireNonNull(detail);
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setString(1, detail.getDetailId());
            ps.setString(2, detail.getReservationId());
            ps.setString(3, detail.getRoomId());
            ps.setBigDecimal(4, detail.getActualRentalPrice());
            ps.setBoolean(5, detail.getRentalType() != null ? detail.getRentalType() : false);
            ps.setString(6, detail.getStatusRD() != null ? detail.getStatusRD() : "Pending");
            ps.executeUpdate();
        }
    }

    @Override
    public long countActiveReservationDetails() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(COUNT_ACTIVE_DETAILS);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getLong("c");
            }
        }
        return 0L;
    }

    @Override
    public long countActiveReservationDetailsBookedInMonth(int year, int month) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(COUNT_ACTIVE_BOOKED_MONTH)) {
            ps.setInt(1, year);
            ps.setInt(2, month);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong("c");
                }
            }
        }
        return 0L;
    }

    @Override
    public long countActiveReservationDetailsBookedInYear(int year) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(COUNT_ACTIVE_BOOKED_YEAR)) {
            ps.setInt(1, year);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong("c");
                }
            }
        }
        return 0L;
    }

    @Override
    public long sumOccupiedRoomNightsInYear(int year) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SUM_OCCUPIED_ROOM_NIGHTS_YEAR)) {
            ps.setInt(1, year);
            ps.setInt(2, year);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong("occupiedRoomNights");
                }
            }
        }
        return 0L;
    }

    @Override
    public int countCheckInsOnDate(LocalDate date) throws SQLException {
        if (date == null) {
            return 0;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(COUNT_CHECKINS_DAY)) {
            ps.setDate(1, Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("c");
                }
            }
        }
        return 0;
    }

    @Override
    public List<DashboardCheckInRow> findCheckInsOnDate(LocalDate date, int limit) throws SQLException {
        List<DashboardCheckInRow> out = new ArrayList<>();
        if (date == null) {
            return out;
        }
        int cap = Math.max(1, Math.min(limit, 50));
        DateTimeFormatter hm = DateTimeFormatter.ofPattern("HH:mm");
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_CHECKINS_DAY)) {
            ps.setInt(1, cap);
            ps.setDate(2, Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String name = rs.getString("fullName");
                    String typeName = rs.getString("typeName");
                    String roomName = rs.getString("roomName");
                    Timestamp evt = rs.getTimestamp("evt");
                    String timeHm = evt != null ? hm.format(evt.toLocalDateTime().toLocalTime()) : "—";
                    String typeRoom = (typeName != null ? typeName : "") + " — " + (roomName != null ? roomName : "?");
                    out.add(new DashboardCheckInRow(name != null ? name : "Khách", typeRoom, timeHm));
                }
            }
        }
        return out;
    }

    @Override
    public Optional<LocalDateTime> findFirstPendingPreBookedCheckInForRoomOnDate(String roomId, LocalDate date) throws SQLException {
        if (roomId == null || date == null) {
            return Optional.empty();
        }
        String sql = """
                SELECT TOP 1 r.expectedCheckIn
                FROM ReservationDetail rd
                INNER JOIN Reservation r ON r.reservationId = rd.reservationId
                WHERE rd.roomId = ?
                  AND rd.statusRD = 'Pending'
                  AND r.bookingType = 'PreBooked'
                  AND r.statusReservation = 'Pending'
                  AND CAST(r.expectedCheckIn AS DATE) = ?
                ORDER BY r.expectedCheckIn ASC
                """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, roomId.trim());
            ps.setDate(2, Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Timestamp ts = rs.getTimestamp("expectedCheckIn");
                    if (ts != null) {
                        return Optional.of(ts.toLocalDateTime());
                    }
                }
            }
        }
        return Optional.empty();
    }

    private static ReservationDetail mapRow(ResultSet rs) throws SQLException {
        ReservationDetail d = new ReservationDetail();
        d.setDetailId(rs.getString("detailId"));
        d.setReservationId(rs.getString("reservationId"));
        d.setRoomId(rs.getString("roomId"));
        d.setActualRentalPrice(rs.getBigDecimal("actualRentalPrice"));
        d.setRentalType(rs.getObject("rentalType") != null ? rs.getBoolean("rentalType") : null);
        d.setStatusRD(rs.getString("statusRD"));
        Timestamp in = rs.getTimestamp("actualCheckInTime");
        d.setActualCheckInTime(in != null ? in.toLocalDateTime() : null);
        Timestamp out = rs.getTimestamp("actualCheckOutTime");
        d.setActualCheckOutTime(out != null ? out.toLocalDateTime() : null);
        return d;
    }
}
