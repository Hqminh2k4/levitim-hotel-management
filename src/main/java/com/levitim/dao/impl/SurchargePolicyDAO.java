package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.ISurchargePolicyDAO;
import com.levitim.entities.SurchargePolicy;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SurchargePolicyDAO implements ISurchargePolicyDAO {

    private static final String SELECT_EFFECTIVE = """
            SELECT TOP 1 policyId, roomTypeId, surchargeType, timeFrom, timeTo, minSafeTime, penaltyPercent, validFrom, validTo
            FROM SurchargePolicy
            WHERE roomTypeId = ? AND surchargeType = ?
              AND validFrom <= ?
              AND (validTo IS NULL OR validTo >= ?)
            ORDER BY validFrom DESC
            """;

    private static final String SELECT_ALL = """
            SELECT policyId, roomTypeId, surchargeType, timeFrom, timeTo, minSafeTime, penaltyPercent, validFrom, validTo
            FROM SurchargePolicy
            ORDER BY roomTypeId, surchargeType, validFrom DESC
            """;

    private static final String INSERT = """
            INSERT INTO SurchargePolicy (policyId, roomTypeId, surchargeType, timeFrom, timeTo, minSafeTime, penaltyPercent, validFrom, validTo)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String UPDATE = """
            UPDATE SurchargePolicy
            SET roomTypeId = ?, surchargeType = ?, timeFrom = ?, timeTo = ?, minSafeTime = ?, penaltyPercent = ?, validFrom = ?, validTo = ?
            WHERE policyId = ?
            """;

    private static final String DELETE = "DELETE FROM SurchargePolicy WHERE policyId = ?";

    @Override
    public Optional<SurchargePolicy> findEffective(String roomTypeId, String surchargeType, LocalDateTime at) throws SQLException {
        if (roomTypeId == null || roomTypeId.isBlank() || surchargeType == null || at == null) {
            return Optional.empty();
        }
        Timestamp ts = Timestamp.valueOf(at);
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_EFFECTIVE)) {
            ps.setString(1, roomTypeId.trim());
            ps.setString(2, surchargeType.trim());
            ps.setTimestamp(3, ts);
            ps.setTimestamp(4, ts);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(map(rs));
            }
        }
    }

    private static SurchargePolicy map(ResultSet rs) throws SQLException {
        SurchargePolicy p = new SurchargePolicy();
        p.setPolicyId(rs.getString("policyId"));
        p.setRoomTypeId(rs.getString("roomTypeId"));
        p.setSurchargeType(rs.getString("surchargeType"));
        Time tf = rs.getTime("timeFrom");
        p.setTimeFrom(tf != null ? tf.toLocalTime() : null);
        Time tt = rs.getTime("timeTo");
        p.setTimeTo(tt != null ? tt.toLocalTime() : null);
        int min = rs.getInt("minSafeTime");
        p.setMinSafeTime(rs.wasNull() ? null : min);
        p.setPenaltyPercent(rs.getBigDecimal("penaltyPercent"));
        Timestamp vf = rs.getTimestamp("validFrom");
        p.setValidFrom(vf != null ? vf.toLocalDateTime() : null);
        Timestamp vt = rs.getTimestamp("validTo");
        p.setValidTo(vt != null ? vt.toLocalDateTime() : null);
        return p;
    }

    @Override
    public List<SurchargePolicy> findAllOrdered() throws SQLException {
        List<SurchargePolicy> out = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(map(rs));
            }
        }
        return out;
    }

    @Override
    public void insert(SurchargePolicy p) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT)) {
            bindMutation(ps, p, false);
            ps.executeUpdate();
        }
    }

    @Override
    public int update(SurchargePolicy p) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE)) {
            bindMutation(ps, p, true);
            return ps.executeUpdate();
        }
    }

    @Override
    public int deleteById(String policyId) throws SQLException {
        if (policyId == null || policyId.isBlank()) {
            return 0;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(DELETE)) {
            ps.setString(1, policyId.trim());
            return ps.executeUpdate();
        }
    }

    private static void bindMutation(PreparedStatement ps, SurchargePolicy p, boolean forUpdate) throws SQLException {
        int i = 1;
        if (!forUpdate) {
            ps.setString(i++, p.getPolicyId());
        }
        ps.setString(i++, p.getRoomTypeId());
        ps.setString(i++, p.getSurchargeType());
        if (p.getTimeFrom() != null) {
            ps.setTime(i++, Time.valueOf(p.getTimeFrom()));
        } else {
            ps.setNull(i++, Types.TIME);
        }
        if (p.getTimeTo() != null) {
            ps.setTime(i++, Time.valueOf(p.getTimeTo()));
        } else {
            ps.setNull(i++, Types.TIME);
        }
        if (p.getMinSafeTime() != null) {
            ps.setInt(i++, p.getMinSafeTime());
        } else {
            ps.setNull(i++, Types.INTEGER);
        }
        ps.setBigDecimal(i++, p.getPenaltyPercent());
        ps.setTimestamp(i++, p.getValidFrom() != null ? Timestamp.valueOf(p.getValidFrom()) : null);
        if (p.getValidTo() != null) {
            ps.setTimestamp(i++, Timestamp.valueOf(p.getValidTo()));
        } else {
            ps.setNull(i++, Types.TIMESTAMP);
        }
        if (forUpdate) {
            ps.setString(i, p.getPolicyId());
        }
    }
}
