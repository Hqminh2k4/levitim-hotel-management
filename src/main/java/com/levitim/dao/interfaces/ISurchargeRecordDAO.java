package com.levitim.dao.interfaces;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalDateTime;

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
}
