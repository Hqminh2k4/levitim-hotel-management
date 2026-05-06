package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IStayExtensionDAO;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;

public class StayExtensionDAO implements IStayExtensionDAO {

    private static final String INSERT = """
            INSERT INTO StayExtension (extensionId, reservationDetailId, oldCheckOutTime, newCheckOutTime,
                oldPrice, newPrice, createdAt, createdByStaffId, remarks)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    @Override
    public void insert(String extensionId,
                       String reservationDetailId,
                       LocalDateTime oldCheckOutTime,
                       LocalDateTime newCheckOutTime,
                       BigDecimal oldPrice,
                       BigDecimal newPrice,
                       LocalDateTime createdAt,
                       String createdByStaffId,
                       String remarks) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT)) {
            ps.setString(1, extensionId.trim());
            ps.setString(2, reservationDetailId.trim());
            ps.setTimestamp(3, Timestamp.valueOf(oldCheckOutTime));
            ps.setTimestamp(4, Timestamp.valueOf(newCheckOutTime));
            if (oldPrice == null) {
                ps.setNull(5, Types.DECIMAL);
            } else {
                ps.setBigDecimal(5, oldPrice);
            }
            if (newPrice == null) {
                ps.setNull(6, Types.DECIMAL);
            } else {
                ps.setBigDecimal(6, newPrice);
            }
            ps.setTimestamp(7, Timestamp.valueOf(createdAt != null ? createdAt : LocalDateTime.now()));
            ps.setString(8, createdByStaffId.trim());
            if (remarks == null || remarks.isBlank()) {
                ps.setNull(9, Types.NVARCHAR);
            } else {
                ps.setString(9, remarks.trim());
            }
            ps.executeUpdate();
        }
    }
}
