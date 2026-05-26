package com.levitim.dao.interfaces;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalDateTime;
import java.util.List;

public interface ISurchargeRecordDAO {

    void insertSurchargeRecord(String surchargeId,
                               String reservationDetailId,
                               String staffId,
                               String remarks,
                               LocalDateTime createdAt) throws SQLException;

    void insertTimeSurchargeDetail(String detailId,
                                   String surchargeId,
                                   String policyId,
                                   String surchargeCategory,
                                   Time startTime,
                                   Time endTime,
                                   BigDecimal penaltyPercentage,
                                   int minSafeTime) throws SQLException;

    void insertDamageSurchargeDetail(String detailId,
                                     String surchargeId,
                                     String assetId,
                                     int quantity,
                                     BigDecimal unitPrice) throws SQLException;

    int sumDamageQuantityForDetailAsset(String reservationDetailId, String assetId) throws SQLException;

    List<DamageChargeRow> findDamageChargesByReservationId(String reservationId) throws SQLException;

    List<TimeChargeRow> findTimeChargesByReservationId(String reservationId) throws SQLException;

    record DamageChargeRow(String detailId,
                           String surchargeDetailId,
                           String assetName,
                           int quantity,
                           BigDecimal unitPrice,
                           LocalDateTime createdAt,
                           String remarks) {
    }

    record TimeChargeRow(String detailId,
                         String surchargeDetailId,
                         String category,
                         BigDecimal penaltyPercentage,
                         BigDecimal baseAmount,
                         LocalDateTime createdAt,
                         String remarks) {
    }
}
