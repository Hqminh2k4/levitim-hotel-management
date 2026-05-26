package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IRoomChangeRecordDAO;
import com.levitim.entities.RoomChangeRecord;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class RoomChangeRecordDAO implements IRoomChangeRecordDAO {

    private static final String INSERT = """
            INSERT INTO RoomChangeRecord (recordId, reservationDetailId, oldRoomId, newRoomId, oldUnitPrice, newUnitPrice, remarks, effectiveFrom, createdAt, staffId)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String FIND_BY_RESERVATION = """
            SELECT rc.recordId, rc.reservationDetailId, rc.oldRoomId, rc.newRoomId, rc.oldUnitPrice, rc.newUnitPrice,
                   rc.remarks, rc.effectiveFrom, rc.createdAt, rc.staffId
            FROM RoomChangeRecord rc
            INNER JOIN ReservationDetail rd ON rd.detailId = rc.reservationDetailId
            WHERE rd.reservationId = ?
            ORDER BY rc.effectiveFrom, rc.createdAt, rc.recordId
            """;

    @Override
    public void insert(String recordId,
                       String reservationDetailId,
                       String oldRoomId,
                       String newRoomId,
                       BigDecimal oldUnitPrice,
                       BigDecimal newUnitPrice,
                       String remarks,
                       LocalDateTime effectiveFrom,
                       LocalDateTime createdAt,
                       String staffId) throws SQLException {
        LocalDateTime created = createdAt != null ? createdAt : LocalDateTime.now();
        LocalDateTime effective = effectiveFrom != null ? effectiveFrom : created;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setString(1, recordId);
            ps.setString(2, reservationDetailId);
            ps.setString(3, oldRoomId);
            ps.setString(4, newRoomId);
            ps.setBigDecimal(5, oldUnitPrice);
            ps.setBigDecimal(6, newUnitPrice);
            ps.setString(7, remarks);
            ps.setTimestamp(8, Timestamp.valueOf(effective));
            ps.setTimestamp(9, Timestamp.valueOf(created));
            ps.setString(10, staffId);
            ps.executeUpdate();
        }
    }

    @Override
    public List<RoomChangeRecord> findByReservationId(String reservationId) throws SQLException {
        List<RoomChangeRecord> result = new ArrayList<>();
        if (reservationId == null || reservationId.isBlank()) {
            return result;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(FIND_BY_RESERVATION)) {
            ps.setString(1, reservationId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    RoomChangeRecord record = new RoomChangeRecord();
                    record.setRecordId(rs.getString("recordId"));
                    record.setReservationDetailId(rs.getString("reservationDetailId"));
                    record.setOldRoomId(rs.getString("oldRoomId"));
                    record.setNewRoomId(rs.getString("newRoomId"));
                    record.setOldUnitPrice(rs.getBigDecimal("oldUnitPrice"));
                    record.setNewUnitPrice(rs.getBigDecimal("newUnitPrice"));
                    record.setRemarks(rs.getString("remarks"));
                    Timestamp effectiveFrom = rs.getTimestamp("effectiveFrom");
                    record.setEffectiveFrom(effectiveFrom == null ? null : effectiveFrom.toLocalDateTime());
                    Timestamp createdAt = rs.getTimestamp("createdAt");
                    record.setCreatedAt(createdAt == null ? null : createdAt.toLocalDateTime());
                    record.setStaffId(rs.getString("staffId"));
                    result.add(record);
                }
            }
        }
        return result;
    }
}
