package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IRoomChangeRecordDAO;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

public class RoomChangeRecordDAO implements IRoomChangeRecordDAO {

    private static final String INSERT = """
            INSERT INTO RoomChangeRecord (recordId, reservationDetailId, oldRoomId, newRoomId, oldUnitPrice, newUnitPrice, remarks, createdAt, staffId)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    @Override
    public void insert(String recordId,
                       String reservationDetailId,
                       String oldRoomId,
                       String newRoomId,
                       BigDecimal oldUnitPrice,
                       BigDecimal newUnitPrice,
                       String remarks,
                       LocalDateTime createdAt,
                       String staffId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setString(1, recordId);
            ps.setString(2, reservationDetailId);
            ps.setString(3, oldRoomId);
            ps.setString(4, newRoomId);
            ps.setBigDecimal(5, oldUnitPrice);
            ps.setBigDecimal(6, newUnitPrice);
            ps.setString(7, remarks);
            ps.setTimestamp(8, Timestamp.valueOf(createdAt != null ? createdAt : LocalDateTime.now()));
            ps.setString(9, staffId);
            ps.executeUpdate();
        }
    }
}
