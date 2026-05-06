package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IServiceUsageDAO;
import com.levitim.entities.ServiceUsage;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.List;

public class ServiceUsageDAO implements IServiceUsageDAO {

    private static final String INSERT = """
            INSERT INTO ServiceUsage (usageId, reservationDetailId, serviceId, quantity, unitPrice, usageTime, remarks)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;

    @Override
    public void insertAll(List<ServiceUsage> usages) throws SQLException {
        if (usages == null || usages.isEmpty()) {
            return;
        }
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(INSERT)) {
                for (ServiceUsage u : usages) {
                    ps.setString(1, u.getUsageId().trim());
                    ps.setString(2, u.getReservationDetailId().trim());
                    ps.setString(3, u.getServiceId().trim());
                    ps.setInt(4, u.getQuantity());
                    ps.setBigDecimal(5, u.getUnitPrice());
                    ps.setTimestamp(6, Timestamp.valueOf(u.getUsageTime()));
                    if (u.getRemarks() == null || u.getRemarks().isBlank()) {
                        ps.setNull(7, Types.NVARCHAR);
                    } else {
                        ps.setString(7, u.getRemarks().trim());
                    }
                    ps.addBatch();
                }
                ps.executeBatch();
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }
}
