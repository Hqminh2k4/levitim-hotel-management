package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IGuestDetailDAO;
import com.levitim.entities.GuestDetail;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;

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
}
