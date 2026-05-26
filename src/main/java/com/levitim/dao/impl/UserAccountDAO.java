package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IUserAccountDAO;
import com.levitim.dto.admin.UserAccountTableRow;
import com.levitim.entities.UserAccount;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class UserAccountDAO implements IUserAccountDAO {

    private static final String SELECT_BY_USERNAME = "SELECT accountId, staffId, roleName, username, passwordHash, isActive FROM UserAccount WHERE username = ?";

    private static final String SELECT_BY_STAFF_EMAIL = """
            SELECT ua.accountId, ua.staffId, ua.roleName, ua.username, ua.passwordHash, ua.isActive
            FROM UserAccount ua
            INNER JOIN Staff s ON s.staffId = ua.staffId
            WHERE LOWER(LTRIM(RTRIM(s.email))) = LOWER(LTRIM(RTRIM(?)))
            """;

    private static final String UPDATE_PASSWORD_HASH = """
            UPDATE UserAccount SET passwordHash = ? WHERE username = ?
            """;

    private static final String SELECT_ALL_JOIN_STAFF = """
            SELECT ua.accountId, ua.username, ua.roleName, ua.isActive, ua.staffId, s.fullName AS staffFullName
            FROM UserAccount ua
            INNER JOIN Staff s ON s.staffId = ua.staffId
            ORDER BY ua.username
            """;

    private static final String INSERT = """
            INSERT INTO UserAccount (accountId, staffId, roleName, username, passwordHash, isActive)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

    private static final String UPDATE_META = """
            UPDATE UserAccount SET roleName = ?, isActive = ? WHERE accountId = ?
            """;

    private static final String DELETE_BY_ID = "DELETE FROM UserAccount WHERE accountId = ?";

    private static final String EXISTS_USERNAME = "SELECT COUNT(*) AS c FROM UserAccount WHERE username = ?";

    private static final String COUNT_STAFF = "SELECT COUNT(*) AS c FROM UserAccount WHERE staffId = ?";

    private static final String COUNT_ACTIVE_STAFF = """
            SELECT COUNT(*) AS c
            FROM UserAccount
            WHERE staffId = ?
              AND isActive = 1
            """;

    @Override
    public UserAccount findByUsername(String username) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BY_USERNAME)) {

            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapUserAccount(rs);
                }
            }
        }
        return null;
    }

    @Override
    public UserAccount findByStaffEmail(String email) throws SQLException {
        if (email == null || email.isBlank()) {
            return null;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BY_STAFF_EMAIL)) {
            ps.setString(1, email.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapUserAccount(rs);
                }
            }
        }
        return null;
    }

    @Override
    public boolean updatePasswordHash(String username, String newPasswordHash) throws SQLException {
        if (username == null || username.isBlank()) {
            return false;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE_PASSWORD_HASH)) {
            ps.setString(1, newPasswordHash);
            ps.setString(2, username.trim());
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public List<UserAccountTableRow> listAllWithStaff() throws SQLException {
        List<UserAccountTableRow> out = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_ALL_JOIN_STAFF);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(new UserAccountTableRow(
                        rs.getString("accountId"),
                        rs.getString("username"),
                        rs.getString("roleName"),
                        rs.getBoolean("isActive"),
                        rs.getString("staffId"),
                        rs.getString("staffFullName")
                ));
            }
        }
        return out;
    }

    @Override
    public void insertAccount(UserAccount account) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setString(1, account.getAccountId().trim());
            ps.setString(2, account.getStaffId().trim());
            ps.setString(3, account.getRoleName().trim());
            ps.setString(4, account.getUsername().trim());
            ps.setString(5, account.getPasswordHash());
            ps.setBoolean(6, account.getIsActive() == null || account.getIsActive());
            ps.executeUpdate();
        }
    }

    @Override
    public int updateAccountMeta(String accountId, String roleName, boolean isActive) throws SQLException {
        if (accountId == null || accountId.isBlank()) {
            return 0;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE_META)) {
            ps.setString(1, roleName.trim());
            ps.setBoolean(2, isActive);
            ps.setString(3, accountId.trim());
            return ps.executeUpdate();
        }
    }

    @Override
    public int deleteByAccountId(String accountId) throws SQLException {
        if (accountId == null || accountId.isBlank()) {
            return 0;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(DELETE_BY_ID)) {
            ps.setString(1, accountId.trim());
            return ps.executeUpdate();
        }
    }

    @Override
    public boolean existsUsername(String username) throws SQLException {
        if (username == null || username.isBlank()) {
            return false;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(EXISTS_USERNAME)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt("c") > 0;
            }
        }
    }

    @Override
    public int countByStaffId(String staffId) throws SQLException {
        if (staffId == null || staffId.isBlank()) {
            return 0;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(COUNT_STAFF)) {
            ps.setString(1, staffId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("c");
                }
            }
        }
        return 0;
    }

    @Override
    public boolean hasActiveAccountForStaff(String staffId) throws SQLException {
        if (staffId == null || staffId.isBlank()) {
            return false;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(COUNT_ACTIVE_STAFF)) {
            ps.setString(1, staffId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt("c") > 0;
            }
        }
    }

    private static UserAccount mapUserAccount(ResultSet rs) throws SQLException {
        UserAccount ua = new UserAccount();
        ua.setAccountId(rs.getString("accountId"));
        ua.setStaffId(rs.getString("staffId"));
        ua.setRoleName(rs.getString("roleName"));
        ua.setUsername(rs.getString("username"));
        ua.setPasswordHash(rs.getString("passwordHash"));
        ua.setIsActive(rs.getBoolean("isActive"));
        return ua;
    }
}
