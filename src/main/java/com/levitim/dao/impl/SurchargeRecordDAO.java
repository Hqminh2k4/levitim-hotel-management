package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.ISurchargeRecordDAO;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SurchargeRecordDAO implements ISurchargeRecordDAO {

    private static final String INSERT_HEADER = """
            INSERT INTO SurchargeRecord (surchargeId, reservationDetailId, createdAt, createdByStaffId, remarks)
            VALUES (?, ?, ?, ?, ?)
            """;

    private static final String INSERT_TIME_DETAIL = """
            INSERT INTO TimeSurchargeDetail (detailId, surchargeId, policyId, surchargeCategory, startTime, endTime, penaltyPercentage, minSafeTime)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String INSERT_DAMAGE_DETAIL = """
            INSERT INTO DamageSurchargeDetail (detailId, surchargeId, assetId, quantity, unitPrice)
            VALUES (?, ?, ?, ?, ?)
            """;

    private static final String SUM_DAMAGE_QTY_FOR_DETAIL_ASSET = """
            SELECT COALESCE(SUM(dsd.quantity), 0) AS qty
            FROM DamageSurchargeDetail dsd
            INNER JOIN SurchargeRecord sr ON sr.surchargeId = dsd.surchargeId
            WHERE sr.reservationDetailId = ?
              AND dsd.assetId = ?
            """;

    private static final String FIND_DAMAGE_BY_RESERVATION = """
            SELECT sr.reservationDetailId, dsd.detailId, COALESCE(ra.assetName, dsd.assetId) AS assetName,
                   dsd.quantity, dsd.unitPrice, sr.createdAt, sr.remarks
            FROM DamageSurchargeDetail dsd
            INNER JOIN SurchargeRecord sr ON sr.surchargeId = dsd.surchargeId
            INNER JOIN ReservationDetail rd ON rd.detailId = sr.reservationDetailId
            LEFT JOIN RoomAsset ra ON ra.assetId = dsd.assetId
            WHERE rd.reservationId = ?
            ORDER BY sr.createdAt, dsd.detailId
            """;

    private static final String FIND_TIME_BY_RESERVATION = """
            SELECT sr.reservationDetailId, tsd.detailId, tsd.surchargeCategory, tsd.penaltyPercentage,
                   CASE
                       WHEN rd.rentalType = 0 AND DATEDIFF(DAY, CAST(r.expectedCheckIn AS date), CAST(r.expectedCheckOut AS date)) > 0
                           THEN rd.actualRentalPrice / DATEDIFF(DAY, CAST(r.expectedCheckIn AS date), CAST(r.expectedCheckOut AS date))
                       ELSE rd.actualRentalPrice
                   END AS baseAmount,
                   sr.createdAt, sr.remarks
            FROM TimeSurchargeDetail tsd
            INNER JOIN SurchargeRecord sr ON sr.surchargeId = tsd.surchargeId
            INNER JOIN ReservationDetail rd ON rd.detailId = sr.reservationDetailId
            INNER JOIN Reservation r ON r.reservationId = rd.reservationId
            WHERE rd.reservationId = ?
            ORDER BY sr.createdAt, tsd.detailId
            """;

    @Override
    public void insertSurchargeRecord(String surchargeId,
                                      String reservationDetailId,
                                      String staffId,
                                      String remarks,
                                      LocalDateTime createdAt) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT_HEADER)) {
            ps.setString(1, surchargeId);
            ps.setString(2, reservationDetailId);
            ps.setTimestamp(3, Timestamp.valueOf(createdAt != null ? createdAt : LocalDateTime.now()));
            ps.setString(4, staffId);
            ps.setString(5, remarks);
            ps.executeUpdate();
        }
    }

    @Override
    public void insertTimeSurchargeDetail(String detailId,
                                          String surchargeId,
                                          String policyId,
                                          String surchargeCategory,
                                          Time startTime,
                                          Time endTime,
                                          BigDecimal penaltyPercentage,
                                          int minSafeTime) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT_TIME_DETAIL)) {
            ps.setString(1, detailId);
            ps.setString(2, surchargeId);
            ps.setString(3, policyId);
            ps.setString(4, surchargeCategory);
            ps.setTime(5, startTime);
            ps.setTime(6, endTime);
            ps.setBigDecimal(7, penaltyPercentage);
            ps.setInt(8, minSafeTime);
            ps.executeUpdate();
        }
    }

    @Override
    public void insertDamageSurchargeDetail(String detailId,
                                            String surchargeId,
                                            String assetId,
                                            int quantity,
                                            BigDecimal unitPrice) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT_DAMAGE_DETAIL)) {
            ps.setString(1, detailId.trim());
            ps.setString(2, surchargeId.trim());
            ps.setString(3, assetId.trim());
            ps.setInt(4, quantity);
            ps.setBigDecimal(5, unitPrice);
            ps.executeUpdate();
        }
    }

    @Override
    public int sumDamageQuantityForDetailAsset(String reservationDetailId, String assetId) throws SQLException {
        if (reservationDetailId == null || reservationDetailId.isBlank() || assetId == null || assetId.isBlank()) {
            return 0;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(SUM_DAMAGE_QTY_FOR_DETAIL_ASSET)) {
            ps.setString(1, reservationDetailId.trim());
            ps.setString(2, assetId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Math.max(0, rs.getInt("qty")) : 0;
            }
        }
    }

    @Override
    public List<DamageChargeRow> findDamageChargesByReservationId(String reservationId) throws SQLException {
        List<DamageChargeRow> result = new ArrayList<>();
        if (reservationId == null || reservationId.isBlank()) {
            return result;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(FIND_DAMAGE_BY_RESERVATION)) {
            ps.setString(1, reservationId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp createdAt = rs.getTimestamp("createdAt");
                    result.add(new DamageChargeRow(
                            rs.getString("reservationDetailId"),
                            rs.getString("detailId"),
                            rs.getString("assetName"),
                            rs.getInt("quantity"),
                            rs.getBigDecimal("unitPrice"),
                            createdAt == null ? null : createdAt.toLocalDateTime(),
                            rs.getString("remarks")));
                }
            }
        }
        return result;
    }

    @Override
    public List<TimeChargeRow> findTimeChargesByReservationId(String reservationId) throws SQLException {
        List<TimeChargeRow> result = new ArrayList<>();
        if (reservationId == null || reservationId.isBlank()) {
            return result;
        }
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(FIND_TIME_BY_RESERVATION)) {
            ps.setString(1, reservationId.trim());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp createdAt = rs.getTimestamp("createdAt");
                    result.add(new TimeChargeRow(
                            rs.getString("reservationDetailId"),
                            rs.getString("detailId"),
                            rs.getString("surchargeCategory"),
                            rs.getBigDecimal("penaltyPercentage"),
                            rs.getBigDecimal("baseAmount"),
                            createdAt == null ? null : createdAt.toLocalDateTime(),
                            rs.getString("remarks")));
                }
            }
        }
        return result;
    }
}
