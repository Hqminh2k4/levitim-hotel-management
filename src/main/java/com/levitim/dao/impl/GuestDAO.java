package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IGuestDAO;
import com.levitim.entities.Guest;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class GuestDAO implements IGuestDAO {

    private static final String SELECT_TOP = """
            SELECT TOP (?) guestId, fullName, identityCard, phone, email, guestAddress, gender, dateOfBirth, nationality
            FROM Guest
            ORDER BY fullName
            """;

    private static final String SELECT_SEARCH = """
            SELECT TOP (?) guestId, fullName, identityCard, phone, email, guestAddress, gender, dateOfBirth, nationality
            FROM Guest
            WHERE fullName LIKE ? OR identityCard LIKE ? OR phone LIKE ? OR email LIKE ?
            ORDER BY fullName
            """;

    private static final String SELECT_BY_ID = """
            SELECT guestId, fullName, identityCard, phone, email, guestAddress, gender, dateOfBirth, nationality
            FROM Guest
            WHERE guestId = ?
            """;

    private static final String SELECT_BY_IDENTITY = """
            SELECT TOP 1 guestId, fullName, identityCard, phone, email, guestAddress, gender, dateOfBirth, nationality
            FROM Guest
            WHERE LTRIM(RTRIM(identityCard)) = LTRIM(RTRIM(?))
            """;

    private static final String COUNT_ALL = "SELECT COUNT(*) AS c FROM Guest";

    private static final String INSERT = """
            INSERT INTO Guest (guestId, fullName, identityCard, phone, email, guestAddress, gender, dateOfBirth, nationality)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String UPDATE = """
            UPDATE Guest SET fullName = ?, identityCard = ?, phone = ?, email = ?, guestAddress = ?, gender = ?, dateOfBirth = ?, nationality = ?
            WHERE guestId = ?
            """;

    private static final String DELETE = "DELETE FROM Guest WHERE guestId = ?";

    @Override
    public List<Guest> findTopOrderByName(int limit) throws SQLException {
        int cap = Math.max(1, Math.min(limit, 500));
        List<Guest> out = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_TOP)) {
            ps.setInt(1, cap);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(mapGuest(rs));
                }
            }
        }
        return out;
    }

    @Override
    public List<Guest> searchByKeyword(String keywordContains, int limit) throws SQLException {
        if (keywordContains == null || keywordContains.isBlank()) {
            return findTopOrderByName(limit);
        }
        int cap = Math.max(1, Math.min(limit, 500));
        String pat = "%" + keywordContains.trim() + "%";
        List<Guest> out = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_SEARCH)) {
            ps.setInt(1, cap);
            ps.setString(2, pat);
            ps.setString(3, pat);
            ps.setString(4, pat);
            ps.setString(5, pat);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(mapGuest(rs));
                }
            }
        }
        return out;
    }

    private static Guest mapGuest(ResultSet rs) throws SQLException {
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
        return g;
    }

    @Override
    public Optional<Guest> findByGuestId(String guestId) throws SQLException {
        if (guestId == null || guestId.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BY_ID)) {
            ps.setString(1, guestId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(mapGuest(rs));
            }
        }
    }

    @Override
    public Optional<Guest> findByIdentityCard(String identityCard) throws SQLException {
        if (identityCard == null || identityCard.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BY_IDENTITY)) {
            ps.setString(1, identityCard.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(mapGuest(rs));
            }
        }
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
    public void insertGuest(Guest guest) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setString(1, guest.getGuestId().trim());
            ps.setString(2, guest.getFullName() != null ? guest.getFullName().trim() : "");
            ps.setString(3, guest.getIdentityCard() != null ? guest.getIdentityCard().trim() : "");
            ps.setString(4, guest.getPhone() != null ? guest.getPhone().trim() : "");
            ps.setString(5, guest.getEmail() != null && !guest.getEmail().isBlank() ? guest.getEmail().trim() : null);
            ps.setString(6, guest.getGuestAddress());
            if (guest.getGender() == null) {
                ps.setNull(7, Types.BIT);
            } else {
                ps.setBoolean(7, guest.getGender());
            }
            if (guest.getDateOfBirth() != null) {
                ps.setTimestamp(8, Timestamp.valueOf(guest.getDateOfBirth()));
            } else {
                ps.setNull(8, Types.TIMESTAMP);
            }
            ps.setString(9, guest.getNationality() != null ? guest.getNationality().trim() : "Vietnam");
            ps.executeUpdate();
        }
    }

    @Override
    public int updateGuest(Guest guest) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE)) {
            ps.setString(1, guest.getFullName() != null ? guest.getFullName().trim() : "");
            ps.setString(2, guest.getIdentityCard() != null ? guest.getIdentityCard().trim() : "");
            ps.setString(3, guest.getPhone() != null ? guest.getPhone().trim() : "");
            ps.setString(4, guest.getEmail() != null && !guest.getEmail().isBlank() ? guest.getEmail().trim() : null);
            ps.setString(5, guest.getGuestAddress());
            if (guest.getGender() == null) {
                ps.setNull(6, Types.BIT);
            } else {
                ps.setBoolean(6, guest.getGender());
            }
            if (guest.getDateOfBirth() != null) {
                ps.setTimestamp(7, Timestamp.valueOf(guest.getDateOfBirth()));
            } else {
                ps.setNull(7, Types.TIMESTAMP);
            }
            ps.setString(8, guest.getNationality() != null ? guest.getNationality().trim() : "Vietnam");
            ps.setString(9, guest.getGuestId().trim());
            return ps.executeUpdate();
        }
    }

    @Override
    public int deleteGuest(String guestId) throws SQLException {
        if (guestId == null || guestId.isBlank()) {
            return 0;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(DELETE)) {
            ps.setString(1, guestId.trim());
            return ps.executeUpdate();
        }
    }
}
