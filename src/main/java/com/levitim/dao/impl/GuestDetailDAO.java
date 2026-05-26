package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IGuestDetailDAO;
import com.levitim.entities.Guest;
import com.levitim.entities.GuestDetail;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class GuestDetailDAO implements IGuestDetailDAO {

    private static final String INSERT = """
            INSERT INTO GuestDetail (guestDetailId, reservationId, detailId, guestId, guestRole)
            VALUES (?, ?, ?, ?, ?)
            """;

    private static final String EXISTS_GUEST_IDENTITY_IN_RESERVATION = """
            SELECT TOP 1 1
            FROM GuestDetail gd
            INNER JOIN Guest g ON g.guestId = gd.guestId
            WHERE gd.reservationId = ?
              AND LTRIM(RTRIM(g.identityCard)) = LTRIM(RTRIM(?))
            """;

    private static final String EXISTS_RESERVATION_GUEST = """
            SELECT TOP 1 1
            FROM GuestDetail
            WHERE reservationId = ?
              AND guestId = ?
            """;

    private static final String EXISTS_ACTIVE_STAY_FOR_GUEST = """
            SELECT TOP 1 1
            FROM GuestDetail gd
            INNER JOIN ReservationDetail rd ON rd.detailId = gd.detailId
            INNER JOIN Reservation r ON r.reservationId = rd.reservationId
            WHERE gd.guestId = ?
              AND rd.statusRD IN ('CheckedIn', 'CheckingOut')
              AND r.statusReservation <> 'Cancelled'
              AND (? IS NULL OR rd.detailId <> ?)
            """;

    private static final String COUNT_GUESTS_FOR_DETAIL = """
            SELECT COUNT(DISTINCT guestId) AS c
            FROM GuestDetail
            WHERE detailId = ?
            """;

    private static final String FIND_GUESTS_FOR_DETAIL = """
            SELECT DISTINCT g.guestId, g.fullName, g.identityCard, g.phone, g.email, g.guestAddress,
                   g.gender, g.dateOfBirth, g.nationality
            FROM GuestDetail gd
            INNER JOIN Guest g ON g.guestId = gd.guestId
            WHERE gd.detailId = ?
            ORDER BY g.fullName
            """;

    private static final String FIND_GUESTS_FOR_RESERVATION = """
            SELECT DISTINCT g.guestId, g.fullName, g.identityCard, g.phone, g.email, g.guestAddress,
                   g.gender, g.dateOfBirth, g.nationality
            FROM GuestDetail gd
            INNER JOIN Guest g ON g.guestId = gd.guestId
            WHERE gd.reservationId = ?
            ORDER BY g.fullName
            """;

    private static final String FIND_REPRESENTATIVE_FOR_RESERVATION = """
            SELECT TOP (1) g.guestId, g.fullName, g.identityCard, g.phone, g.email, g.guestAddress,
                   g.gender, g.dateOfBirth, g.nationality
            FROM GuestDetail gd
            INNER JOIN Guest g ON g.guestId = gd.guestId
            WHERE gd.reservationId = ?
            ORDER BY CASE WHEN gd.guestRole = 'LEADER' THEN 0 ELSE 1 END, gd.guestDetailId
            """;

    private static final String ASSIGN_DETAIL_FOR_IDENTITY_UNBOUND = """
            ;WITH pick AS (
                SELECT TOP (1) gd.guestDetailId
                FROM GuestDetail gd
                INNER JOIN Guest g ON g.guestId = gd.guestId
                WHERE gd.reservationId = ?
                  AND LTRIM(RTRIM(g.identityCard)) = LTRIM(RTRIM(?))
                  AND gd.detailId IS NULL
                ORDER BY gd.guestDetailId
            )
            UPDATE gd
            SET gd.detailId = ?
            FROM GuestDetail gd
            INNER JOIN pick p ON p.guestDetailId = gd.guestDetailId
            """;

    private static final String ASSIGN_DETAIL_FOR_IDENTITY_BOUND = """
            UPDATE gd
            SET gd.detailId = ?
            FROM GuestDetail gd
            INNER JOIN Guest g ON g.guestId = gd.guestId
            WHERE gd.reservationId = ?
              AND LTRIM(RTRIM(g.identityCard)) = LTRIM(RTRIM(?))
              AND gd.detailId = ?
            """;

    private static final String ASSIGN_DETAIL_FOR_GUEST_UNBOUND = """
            ;WITH pick AS (
                SELECT TOP (1) gd.guestDetailId
                FROM GuestDetail gd
                WHERE gd.reservationId = ?
                  AND gd.guestId = ?
                  AND gd.detailId IS NULL
                ORDER BY gd.guestDetailId
            )
            UPDATE gd
            SET gd.detailId = ?
            FROM GuestDetail gd
            INNER JOIN pick p ON p.guestDetailId = gd.guestDetailId
            """;

    private static final String ASSIGN_DETAIL_FOR_GUEST_BOUND = """
            UPDATE GuestDetail
            SET detailId = ?
            WHERE reservationId = ?
              AND guestId = ?
              AND detailId = ?
            """;

    @Override
    public void insertGuestDetail(GuestDetail d) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setString(1, d.getGuestDetailId().trim());
            ps.setString(2, d.getReservationId().trim());
            if (d.getDetailId() == null || d.getDetailId().isBlank()) {
                ps.setNull(3, Types.VARCHAR);
            } else {
                ps.setString(3, d.getDetailId().trim());
            }
            ps.setString(4, d.getGuestId().trim());
            if (d.getGuestRole() == null || d.getGuestRole().isBlank()) {
                ps.setNull(5, Types.NVARCHAR);
            } else {
                ps.setString(5, d.getGuestRole().trim());
            }
            ps.executeUpdate();
        }
    }

    @Override
    public boolean existsGuestIdentityInReservation(String reservationId, String identityCard) throws SQLException {
        if (reservationId == null || reservationId.isBlank() || identityCard == null || identityCard.isBlank()) {
            return false;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(EXISTS_GUEST_IDENTITY_IN_RESERVATION)) {
            ps.setString(1, reservationId.trim());
            ps.setString(2, identityCard.trim());
            return ps.executeQuery().next();
        }
    }

    @Override
    public boolean existsGuestDetailForReservationAndGuest(String reservationId, String guestId) throws SQLException {
        if (reservationId == null || reservationId.isBlank() || guestId == null || guestId.isBlank()) {
            return false;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(EXISTS_RESERVATION_GUEST)) {
            ps.setString(1, reservationId.trim());
            ps.setString(2, guestId.trim());
            return ps.executeQuery().next();
        }
    }

    @Override
    public boolean existsActiveStayForGuest(String guestId, String excludedDetailId) throws SQLException {
        if (guestId == null || guestId.isBlank()) {
            return false;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(EXISTS_ACTIVE_STAY_FOR_GUEST)) {
            ps.setString(1, guestId.trim());
            if (excludedDetailId == null || excludedDetailId.isBlank()) {
                ps.setNull(2, Types.VARCHAR);
                ps.setNull(3, Types.VARCHAR);
            } else {
                ps.setString(2, excludedDetailId.trim());
                ps.setString(3, excludedDetailId.trim());
            }
            return ps.executeQuery().next();
        }
    }

    @Override
    public int countGuestsForDetail(String detailId) throws SQLException {
        if (detailId == null || detailId.isBlank()) {
            return 0;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(COUNT_GUESTS_FOR_DETAIL)) {
            ps.setString(1, detailId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("c") : 0;
            }
        }
    }

    @Override
    public List<Guest> findGuestsForDetail(String detailId) throws SQLException {
        List<Guest> out = new ArrayList<>();
        if (detailId == null || detailId.isBlank()) {
            return out;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(FIND_GUESTS_FOR_DETAIL)) {
            ps.setString(1, detailId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Guest g = new Guest();
                    g.setGuestId(rs.getString("guestId"));
                    g.setFullName(rs.getString("fullName"));
                    g.setIdentityCard(rs.getString("identityCard"));
                    g.setPhone(rs.getString("phone"));
                    g.setEmail(rs.getString("email"));
                    g.setGuestAddress(rs.getString("guestAddress"));
                    if (rs.getObject("gender") != null) {
                        g.setGender(rs.getBoolean("gender"));
                    }
                    Timestamp dob = rs.getTimestamp("dateOfBirth");
                    if (dob != null) {
                        g.setDateOfBirth(dob.toLocalDateTime());
                    }
                    g.setNationality(rs.getString("nationality"));
                    out.add(g);
                }
            }
        }
        return out;
    }

    @Override
    public List<Guest> findGuestsForReservation(String reservationId) throws SQLException {
        List<Guest> out = new ArrayList<>();
        if (reservationId == null || reservationId.isBlank()) {
            return out;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(FIND_GUESTS_FOR_RESERVATION)) {
            ps.setString(1, reservationId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Guest g = new Guest();
                    g.setGuestId(rs.getString("guestId"));
                    g.setFullName(rs.getString("fullName"));
                    g.setIdentityCard(rs.getString("identityCard"));
                    g.setPhone(rs.getString("phone"));
                    g.setEmail(rs.getString("email"));
                    g.setGuestAddress(rs.getString("guestAddress"));
                    if (rs.getObject("gender") != null) {
                        g.setGender(rs.getBoolean("gender"));
                    }
                    Timestamp dob = rs.getTimestamp("dateOfBirth");
                    if (dob != null) {
                        g.setDateOfBirth(dob.toLocalDateTime());
                    }
                    g.setNationality(rs.getString("nationality"));
                    out.add(g);
                }
            }
        }
        return out;
    }

    @Override
    public Optional<Guest> findRepresentativeForReservation(String reservationId) throws SQLException {
        if (reservationId == null || reservationId.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(FIND_REPRESENTATIVE_FOR_RESERVATION)) {
            ps.setString(1, reservationId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Guest g = new Guest();
                g.setGuestId(rs.getString("guestId"));
                g.setFullName(rs.getString("fullName"));
                g.setIdentityCard(rs.getString("identityCard"));
                g.setPhone(rs.getString("phone"));
                g.setEmail(rs.getString("email"));
                g.setGuestAddress(rs.getString("guestAddress"));
                if (rs.getObject("gender") != null) {
                    g.setGender(rs.getBoolean("gender"));
                }
                Timestamp dob = rs.getTimestamp("dateOfBirth");
                if (dob != null) {
                    g.setDateOfBirth(dob.toLocalDateTime());
                }
                g.setNationality(rs.getString("nationality"));
                return Optional.of(g);
            }
        }
    }

    @Override
    public int assignDetailForGuestIdentity(String reservationId, String identityCard, String detailId) throws SQLException {
        if (reservationId == null || reservationId.isBlank()
                || identityCard == null || identityCard.isBlank()
                || detailId == null || detailId.isBlank()) {
            return 0;
        }
        try (Connection conn = DatabaseConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(ASSIGN_DETAIL_FOR_IDENTITY_UNBOUND)) {
                ps.setString(1, reservationId.trim());
                ps.setString(2, identityCard.trim());
                ps.setString(3, detailId.trim());
                int updated = ps.executeUpdate();
                if (updated > 0) {
                    return updated;
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(ASSIGN_DETAIL_FOR_IDENTITY_BOUND)) {
                ps.setString(1, detailId.trim());
                ps.setString(2, reservationId.trim());
                ps.setString(3, identityCard.trim());
                ps.setString(4, detailId.trim());
                return ps.executeUpdate();
            }
        }
    }

    @Override
    public int assignDetailForGuestId(String reservationId, String guestId, String detailId) throws SQLException {
        if (reservationId == null || reservationId.isBlank()
                || guestId == null || guestId.isBlank()
                || detailId == null || detailId.isBlank()) {
            return 0;
        }
        try (Connection conn = DatabaseConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(ASSIGN_DETAIL_FOR_GUEST_UNBOUND)) {
                ps.setString(1, reservationId.trim());
                ps.setString(2, guestId.trim());
                ps.setString(3, detailId.trim());
                int updated = ps.executeUpdate();
                if (updated > 0) {
                    return updated;
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(ASSIGN_DETAIL_FOR_GUEST_BOUND)) {
                ps.setString(1, detailId.trim());
                ps.setString(2, reservationId.trim());
                ps.setString(3, guestId.trim());
                ps.setString(4, detailId.trim());
                return ps.executeUpdate();
            }
        }
    }
}
