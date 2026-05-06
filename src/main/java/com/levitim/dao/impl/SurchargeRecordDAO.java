package com.levitim.dao.impl;

import com.levitim.config.DatabaseConnection;
import com.levitim.dao.interfaces.ISurchargeRecordDAO;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDateTime;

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
}
