package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IStaffDAO;
import com.levitim.entities.Staff;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Data access for {@link Staff} (schema: Staff in final.sql).
 */
public class StaffDAO implements IStaffDAO {

    private static final String SELECT_ALL = """
            SELECT staffId, identityCard, fullName, dateOfBirth, hireDate, contractEndDate,
                   gender, phone, email, staffPosition
            FROM Staff
            ORDER BY fullName ASC
            """;

    private static final String INSERT = """
            INSERT INTO Staff (staffId, identityCard, fullName, dateOfBirth, hireDate, contractEndDate,
                gender, phone, email, staffPosition)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String UPDATE = """
            UPDATE Staff SET
                identityCard = ?, fullName = ?, dateOfBirth = ?, hireDate = ?, contractEndDate = ?,
                gender = ?, phone = ?, email = ?, staffPosition = ?
            WHERE staffId = ?
            """;

    private static final String DELETE = "DELETE FROM Staff WHERE staffId = ?";

    private static final String SELECT_BY_ID = """
            SELECT staffId, identityCard, fullName, dateOfBirth, hireDate, contractEndDate,
                   gender, phone, email, staffPosition
            FROM Staff WHERE staffId = ?
            """;

    private static final String SELECT_BY_EMAIL = """
            SELECT staffId, identityCard, fullName, dateOfBirth, hireDate, contractEndDate,
                   gender, phone, email, staffPosition
            FROM Staff WHERE LOWER(LTRIM(RTRIM(email))) = LOWER(LTRIM(RTRIM(?)))
            """;

    @Override
    public Staff findById(String staffId) throws SQLException {
        if (staffId == null || staffId.isBlank()) {
            return null;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BY_ID)) {
            ps.setString(1, staffId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    @Override
    public List<Staff> findAllOrdered() throws SQLException {
        List<Staff> out = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(mapRow(rs));
            }
        }
        return out;
    }

    @Override
    public void insert(Staff s) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setString(1, s.getStaffId().trim());
            ps.setString(2, s.getIdentityCard().trim());
            ps.setString(3, s.getFullName().trim());
            ps.setTimestamp(4, Timestamp.valueOf(s.getDateOfBirth()));
            ps.setTimestamp(5, Timestamp.valueOf(s.getHireDate()));
            if (s.getContractEndDate() != null) {
                ps.setTimestamp(6, Timestamp.valueOf(s.getContractEndDate()));
            } else {
                ps.setNull(6, Types.TIMESTAMP);
            }
            ps.setBoolean(7, Boolean.TRUE.equals(s.getGender()));
            ps.setString(8, s.getPhone().trim());
            ps.setString(9, s.getEmail().trim());
            ps.setString(10, s.getStaffPosition().trim());
            ps.executeUpdate();
        }
    }

    @Override
    public int update(Staff s) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE)) {
            ps.setString(1, s.getIdentityCard().trim());
            ps.setString(2, s.getFullName().trim());
            ps.setTimestamp(3, Timestamp.valueOf(s.getDateOfBirth()));
            ps.setTimestamp(4, Timestamp.valueOf(s.getHireDate()));
            if (s.getContractEndDate() != null) {
                ps.setTimestamp(5, Timestamp.valueOf(s.getContractEndDate()));
            } else {
                ps.setNull(5, Types.TIMESTAMP);
            }
            ps.setBoolean(6, Boolean.TRUE.equals(s.getGender()));
            ps.setString(7, s.getPhone().trim());
            ps.setString(8, s.getEmail().trim());
            ps.setString(9, s.getStaffPosition().trim());
            ps.setString(10, s.getStaffId().trim());
            return ps.executeUpdate();
        }
    }

    @Override
    public int deleteById(String staffId) throws SQLException {
        if (staffId == null || staffId.isBlank()) {
            return 0;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(DELETE)) {
            ps.setString(1, staffId.trim());
            return ps.executeUpdate();
        }
    }

    @Override
    public Staff findByEmailIgnoreCase(String email) throws SQLException {
        if (email == null || email.isBlank()) {
            return null;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BY_EMAIL)) {
            ps.setString(1, email.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    private static Staff mapRow(ResultSet rs) throws SQLException {
        Staff s = new Staff();
        s.setStaffId(rs.getString("staffId"));
        s.setIdentityCard(rs.getString("identityCard"));
        s.setFullName(rs.getString("fullName"));
        s.setDateOfBirth(toLocalDateTime(rs.getTimestamp("dateOfBirth")));
        s.setHireDate(toLocalDateTime(rs.getTimestamp("hireDate")));
        s.setContractEndDate(toLocalDateTime(rs.getTimestamp("contractEndDate")));
        Object g = rs.getObject("gender");
        if (g != null && !rs.wasNull()) {
            s.setGender(rs.getBoolean("gender"));
        }
        s.setPhone(rs.getString("phone"));
        s.setEmail(rs.getString("email"));
        s.setStaffPosition(rs.getString("staffPosition"));
        return s;
    }

    private static LocalDateTime toLocalDateTime(Timestamp ts) {
        return ts != null ? ts.toLocalDateTime() : null;
    }
}
