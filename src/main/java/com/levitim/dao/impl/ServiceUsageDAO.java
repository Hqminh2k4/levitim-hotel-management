package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.IServiceUsageDAO;
import com.levitim.dto.booking.ServiceUsageSummary;
import com.levitim.entities.ServiceUsage;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class ServiceUsageDAO implements IServiceUsageDAO {

    private static final String INSERT = """
            INSERT INTO ServiceUsage (usageId, reservationDetailId, serviceId, quantity, unitPrice, usageTime, remarks)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String FIND_SUMMARIES_BY_DETAIL = """
            SELECT COALESCE(es.serviceName, su.serviceId) AS serviceName,
                   su.quantity,
                   su.unitPrice,
                   su.quantity * su.unitPrice AS totalAmount,
                   su.usageTime
            FROM ServiceUsage su
            LEFT JOIN ExtraService es ON es.serviceId = su.serviceId
            WHERE su.reservationDetailId = ?
            ORDER BY su.usageTime DESC, su.usageId DESC
            """;

    private static final String FIND_BY_RESERVATION = """
            SELECT su.usageId, su.reservationDetailId, su.serviceId, su.quantity, su.unitPrice, su.usageTime,
                   COALESCE(su.remarks, es.serviceName) AS remarks
            FROM ServiceUsage su
            INNER JOIN ReservationDetail rd ON rd.detailId = su.reservationDetailId
            LEFT JOIN ExtraService es ON es.serviceId = su.serviceId
            WHERE rd.reservationId = ?
            ORDER BY su.usageTime, su.usageId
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

    @Override
    public List<ServiceUsageSummary> findSummariesByReservationDetailId(String reservationDetailId) throws SQLException {
        List<ServiceUsageSummary> result = new ArrayList<>();
        if (reservationDetailId == null || reservationDetailId.isBlank()) {
            return result;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(FIND_SUMMARIES_BY_DETAIL)) {
            ps.setString(1, reservationDetailId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp usageTime = rs.getTimestamp("usageTime");
                    BigDecimal unitPrice = rs.getBigDecimal("unitPrice");
                    BigDecimal totalAmount = rs.getBigDecimal("totalAmount");
                    result.add(new ServiceUsageSummary(
                            rs.getString("serviceName"),
                            rs.getInt("quantity"),
                            unitPrice,
                            totalAmount,
                            usageTime == null ? null : usageTime.toLocalDateTime()));
                }
            }
        }
        return result;
    }

    @Override
    public List<ServiceUsage> findByReservationId(String reservationId) throws SQLException {
        List<ServiceUsage> result = new ArrayList<>();
        if (reservationId == null || reservationId.isBlank()) {
            return result;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(FIND_BY_RESERVATION)) {
            ps.setString(1, reservationId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ServiceUsage usage = new ServiceUsage();
                    usage.setUsageId(rs.getString("usageId"));
                    usage.setReservationDetailId(rs.getString("reservationDetailId"));
                    usage.setServiceId(rs.getString("serviceId"));
                    usage.setQuantity(rs.getInt("quantity"));
                    usage.setUnitPrice(rs.getBigDecimal("unitPrice"));
                    Timestamp usageTime = rs.getTimestamp("usageTime");
                    usage.setUsageTime(usageTime == null ? null : usageTime.toLocalDateTime());
                    usage.setRemarks(rs.getString("remarks"));
                    result.add(usage);
                }
            }
        }
        return result;
    }
}
