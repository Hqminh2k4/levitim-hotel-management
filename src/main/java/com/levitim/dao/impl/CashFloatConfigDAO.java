package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.ICashFloatConfigDAO;
import com.levitim.entities.CashFloatConfig;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CashFloatConfigDAO implements ICashFloatConfigDAO {

    private static final String SELECT_ALL = """
            SELECT configId, floatAmount, validFrom, validTo, remarks
            FROM CashFloatConfig
            ORDER BY validFrom DESC, configId
            """;

    private static final String SELECT_BY_ID = """
            SELECT configId, floatAmount, validFrom, validTo, remarks
            FROM CashFloatConfig
            WHERE configId = ?
            """;

    private static final String INSERT = """
            INSERT INTO CashFloatConfig (configId, floatAmount, validFrom, validTo, remarks)
            VALUES (?, ?, ?, ?, ?)
            """;

    private static final String UPDATE = """
            UPDATE CashFloatConfig SET floatAmount = ?, validFrom = ?, validTo = ?, remarks = ?
            WHERE configId = ?
            """;

    private static final String DELETE = "DELETE FROM CashFloatConfig WHERE configId = ?";

    @Override
    public List<CashFloatConfig> findAllOrdered() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {
            List<CashFloatConfig> out = new ArrayList<>();
            while (rs.next()) {
                out.add(mapRow(rs));
            }
            return out;
        }
    }

    @Override
    public Optional<CashFloatConfig> findById(String configId) throws SQLException {
        if (configId == null || configId.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BY_ID)) {
            ps.setString(1, configId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public void insert(CashFloatConfig c) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setString(1, c.getConfigId().trim());
            ps.setBigDecimal(2, c.getFloatAmount());
            ps.setTimestamp(3, Timestamp.valueOf(c.getValidFrom()));
            setTimestampOrNull(ps, 4, c.getValidTo());
            setStringOrNull(ps, 5, c.getRemarks());
            ps.executeUpdate();
        }
    }

    @Override
    public int update(CashFloatConfig c) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE)) {
            ps.setBigDecimal(1, c.getFloatAmount());
            ps.setTimestamp(2, Timestamp.valueOf(c.getValidFrom()));
            setTimestampOrNull(ps, 3, c.getValidTo());
            setStringOrNull(ps, 4, c.getRemarks());
            ps.setString(5, c.getConfigId().trim());
            return ps.executeUpdate();
        }
    }

    @Override
    public int deleteById(String configId) throws SQLException {
        if (configId == null || configId.isBlank()) {
            return 0;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(DELETE)) {
            ps.setString(1, configId.trim());
            return ps.executeUpdate();
        }
    }

    private static CashFloatConfig mapRow(ResultSet rs) throws SQLException {
        CashFloatConfig c = new CashFloatConfig();
        c.setConfigId(rs.getString("configId"));
        BigDecimal amount = rs.getBigDecimal("floatAmount");
        c.setFloatAmount(amount != null ? amount : BigDecimal.ZERO);
        c.setValidFrom(toLocalDateTime(rs.getTimestamp("validFrom")));
        c.setValidTo(toLocalDateTime(rs.getTimestamp("validTo")));
        c.setRemarks(rs.getString("remarks"));
        return c;
    }

    private static void setTimestampOrNull(PreparedStatement ps, int index, LocalDateTime value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.TIMESTAMP);
        } else {
            ps.setTimestamp(index, Timestamp.valueOf(value));
        }
    }

    private static void setStringOrNull(PreparedStatement ps, int index, String value) throws SQLException {
        if (value == null || value.isBlank()) {
            ps.setNull(index, Types.NVARCHAR);
        } else {
            ps.setString(index, value.trim());
        }
    }

    private static LocalDateTime toLocalDateTime(Timestamp ts) {
        return ts != null ? ts.toLocalDateTime() : null;
    }
}
