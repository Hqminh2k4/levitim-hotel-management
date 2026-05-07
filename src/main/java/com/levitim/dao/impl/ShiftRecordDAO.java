package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IShiftRecordDAO;
import com.levitim.entities.ShiftRecord;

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

public class ShiftRecordDAO implements IShiftRecordDAO {

    private static final String SELECT_ALL = """
            SELECT recordId, shiftId, staffId, workingDate, floatConfigId, actualOpenTime, actualCloseTime,
                   cashCollected, transferCollected, transferPaidOut, remarks, isVaulted
            FROM ShiftRecord
            ORDER BY workingDate DESC, shiftId, staffId
            """;

    private static final String SELECT_BY_ID = """
            SELECT recordId, shiftId, staffId, workingDate, floatConfigId, actualOpenTime, actualCloseTime,
                   cashCollected, transferCollected, transferPaidOut, remarks, isVaulted
            FROM ShiftRecord
            WHERE recordId = ?
            """;

    private static final String INSERT = """
            INSERT INTO ShiftRecord (recordId, shiftId, staffId, workingDate, floatConfigId, actualOpenTime,
                actualCloseTime, cashCollected, transferCollected, transferPaidOut, remarks, isVaulted)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String UPDATE = """
            UPDATE ShiftRecord SET shiftId = ?, staffId = ?, workingDate = ?, floatConfigId = ?, actualOpenTime = ?,
                actualCloseTime = ?, cashCollected = ?, transferCollected = ?, transferPaidOut = ?, remarks = ?, isVaulted = ?
            WHERE recordId = ?
            """;

    private static final String DELETE = "DELETE FROM ShiftRecord WHERE recordId = ?";

    private static final String EXISTS_ASSIGNMENT = """
            SELECT COUNT(1)
            FROM ShiftRecord
            WHERE staffId = ?
              AND shiftId = ?
              AND CONVERT(date, workingDate) = CONVERT(date, ?)
              AND (? IS NULL OR recordId <> ?)
            """;

    private static final String SELECT_OPEN = """
            SELECT TOP 1 recordId
            FROM ShiftRecord
            WHERE staffId = ?
              AND actualOpenTime IS NOT NULL
              AND actualCloseTime IS NULL
            ORDER BY workingDate DESC, recordId DESC
            """;

    private static final String SELECT_LATEST_OPEN = """
            SELECT TOP 1 recordId
            FROM ShiftRecord
            WHERE actualOpenTime IS NOT NULL
              AND actualCloseTime IS NULL
            ORDER BY actualOpenTime DESC, workingDate DESC, recordId DESC
            """;

    @Override
    public List<ShiftRecord> findAllOrdered() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_ALL);
             ResultSet rs = ps.executeQuery()) {
            List<ShiftRecord> out = new ArrayList<>();
            while (rs.next()) {
                out.add(mapRow(rs));
            }
            return out;
        }
    }

    @Override
    public Optional<ShiftRecord> findById(String recordId) throws SQLException {
        if (recordId == null || recordId.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_BY_ID)) {
            ps.setString(1, recordId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public void insert(ShiftRecord r) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT)) {
            bindInsert(ps, r);
            ps.executeUpdate();
        }
    }

    @Override
    public int update(ShiftRecord r) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE)) {
            bindUpdate(ps, r);
            return ps.executeUpdate();
        }
    }

    @Override
    public int deleteById(String recordId) throws SQLException {
        if (recordId == null || recordId.isBlank()) {
            return 0;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(DELETE)) {
            ps.setString(1, recordId.trim());
            return ps.executeUpdate();
        }
    }

    @Override
    public boolean existsAssignment(String staffId, String shiftId, LocalDateTime workingDate, String excludingRecordId) throws SQLException {
        if (staffId == null || staffId.isBlank() || shiftId == null || shiftId.isBlank() || workingDate == null) {
            return false;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(EXISTS_ASSIGNMENT)) {
            ps.setString(1, staffId.trim());
            ps.setString(2, shiftId.trim());
            ps.setTimestamp(3, Timestamp.valueOf(workingDate));
            if (excludingRecordId == null || excludingRecordId.isBlank()) {
                ps.setNull(4, Types.VARCHAR);
                ps.setNull(5, Types.VARCHAR);
            } else {
                ps.setString(4, excludingRecordId.trim());
                ps.setString(5, excludingRecordId.trim());
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    @Override
    public Optional<String> findOpenRecordIdForStaff(String staffId) throws SQLException {
        if (staffId == null || staffId.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_OPEN)) {
            ps.setString(1, staffId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(rs.getString("recordId"));
                }
                return Optional.empty();
            }
        }
    }

    @Override
    public Optional<String> findLatestOpenRecordId() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_LATEST_OPEN);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return Optional.of(rs.getString("recordId"));
            }
            return Optional.empty();
        }
    }

    private static void bindInsert(PreparedStatement ps, ShiftRecord r) throws SQLException {
        ps.setString(1, r.getRecordId().trim());
        ps.setString(2, r.getShiftId().trim());
        ps.setString(3, r.getStaffId().trim());
        ps.setTimestamp(4, Timestamp.valueOf(r.getWorkingDate()));
        ps.setString(5, r.getFloatConfigId().trim());
        setTimestampOrNull(ps, 6, r.getActualOpenTime());
        setTimestampOrNull(ps, 7, r.getActualCloseTime());
        ps.setBigDecimal(8, amountOrZero(r.getCashCollected()));
        ps.setBigDecimal(9, amountOrZero(r.getTransferCollected()));
        ps.setBigDecimal(10, amountOrZero(r.getTransferPaidOut()));
        setStringOrNull(ps, 11, r.getRemarks());
        ps.setBoolean(12, Boolean.TRUE.equals(r.getIsVaulted()));
    }

    private static void bindUpdate(PreparedStatement ps, ShiftRecord r) throws SQLException {
        ps.setString(1, r.getShiftId().trim());
        ps.setString(2, r.getStaffId().trim());
        ps.setTimestamp(3, Timestamp.valueOf(r.getWorkingDate()));
        ps.setString(4, r.getFloatConfigId().trim());
        setTimestampOrNull(ps, 5, r.getActualOpenTime());
        setTimestampOrNull(ps, 6, r.getActualCloseTime());
        ps.setBigDecimal(7, amountOrZero(r.getCashCollected()));
        ps.setBigDecimal(8, amountOrZero(r.getTransferCollected()));
        ps.setBigDecimal(9, amountOrZero(r.getTransferPaidOut()));
        setStringOrNull(ps, 10, r.getRemarks());
        ps.setBoolean(11, Boolean.TRUE.equals(r.getIsVaulted()));
        ps.setString(12, r.getRecordId().trim());
    }

    private static ShiftRecord mapRow(ResultSet rs) throws SQLException {
        ShiftRecord r = new ShiftRecord();
        r.setRecordId(rs.getString("recordId"));
        r.setShiftId(rs.getString("shiftId"));
        r.setStaffId(rs.getString("staffId"));
        r.setWorkingDate(toLocalDateTime(rs.getTimestamp("workingDate")));
        r.setFloatConfigId(rs.getString("floatConfigId"));
        r.setActualOpenTime(toLocalDateTime(rs.getTimestamp("actualOpenTime")));
        r.setActualCloseTime(toLocalDateTime(rs.getTimestamp("actualCloseTime")));
        r.setCashCollected(amountOrZero(rs.getBigDecimal("cashCollected")));
        r.setTransferCollected(amountOrZero(rs.getBigDecimal("transferCollected")));
        r.setTransferPaidOut(amountOrZero(rs.getBigDecimal("transferPaidOut")));
        r.setRemarks(rs.getString("remarks"));
        r.setIsVaulted(rs.getBoolean("isVaulted"));
        if (rs.wasNull()) {
            r.setIsVaulted(false);
        }
        return r;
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

    private static BigDecimal amountOrZero(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    private static LocalDateTime toLocalDateTime(Timestamp ts) {
        return ts != null ? ts.toLocalDateTime() : null;
    }
}
