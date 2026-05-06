package com.levitim.entities;

import java.math.BigDecimal;
import java.time.LocalTime;

public class TimeSurchargeDetail {
    private String detailId;
    private String surchargeId;
    private String policyId;
    private String surchargeCategory;
    private LocalTime startTime;
    private LocalTime endTime;
    private BigDecimal penaltyPercentage;
    private Integer minSafeTime;

    public TimeSurchargeDetail() {
    }

    public TimeSurchargeDetail(String detailId, String surchargeId, String policyId, String surchargeCategory, LocalTime startTime, LocalTime endTime, BigDecimal penaltyPercentage, Integer minSafeTime) {
        this.detailId = detailId;
        this.surchargeId = surchargeId;
        this.policyId = policyId;
        this.surchargeCategory = surchargeCategory;
        this.startTime = startTime;
        this.endTime = endTime;
        this.penaltyPercentage = penaltyPercentage;
        this.minSafeTime = minSafeTime;
    }

    public String getDetailId() {
        return detailId;
    }

    public void setDetailId(String detailId) {
        this.detailId = detailId;
    }

    public String getSurchargeId() {
        return surchargeId;
    }

    public void setSurchargeId(String surchargeId) {
        this.surchargeId = surchargeId;
    }

    public String getPolicyId() {
        return policyId;
    }

    public void setPolicyId(String policyId) {
        this.policyId = policyId;
    }

    public String getSurchargeCategory() {
        return surchargeCategory;
    }

    public void setSurchargeCategory(String surchargeCategory) {
        this.surchargeCategory = surchargeCategory;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public BigDecimal getPenaltyPercentage() {
        return penaltyPercentage;
    }

    public void setPenaltyPercentage(BigDecimal penaltyPercentage) {
        this.penaltyPercentage = penaltyPercentage;
    }

    public Integer getMinSafeTime() {
        return minSafeTime;
    }

    public void setMinSafeTime(Integer minSafeTime) {
        this.minSafeTime = minSafeTime;
    }
}
