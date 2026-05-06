package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IShiftRecordDAO;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class ShiftRecordDAO implements IShiftRecordDAO {

    private static final String SELECT_OPEN = """
            SELECT TOP 1 recordId
            FROM ShiftRecord
            WHERE staffId = ?
              AND actualOpenTime IS NOT NULL
              AND actualCloseTime IS NULL
            ORDER BY workingDate DESC, recordId DESC
            """;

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
}
