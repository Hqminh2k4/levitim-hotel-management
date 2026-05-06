package com.levitim.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;

public class SurchargePolicy {
    private String policyId;
    private String roomTypeId;
    private String surchargeType;
    private LocalTime timeFrom;
    private LocalTime timeTo;
    private Integer minSafeTime;
    private BigDecimal penaltyPercent;
    private LocalDateTime validFrom;
    private LocalDateTime validTo;

    public SurchargePolicy() {
    }

    public SurchargePolicy(String policyId, String roomTypeId, String surchargeType, LocalTime timeFrom, LocalTime timeTo, Integer minSafeTime, BigDecimal penaltyPercent, LocalDateTime validFrom, LocalDateTime validTo) {
        this.policyId = policyId;
        this.roomTypeId = roomTypeId;
        this.surchargeType = surchargeType;
        this.timeFrom = timeFrom;
        this.timeTo = timeTo;
        this.minSafeTime = minSafeTime;
        this.penaltyPercent = penaltyPercent;
        this.validFrom = validFrom;
        this.validTo = validTo;
    }

    public String getPolicyId() {
        return policyId;
    }

    public void setPolicyId(String policyId) {
        this.policyId = policyId;
    }

    public String getRoomTypeId() {
        return roomTypeId;
    }

    public void setRoomTypeId(String roomTypeId) {
        this.roomTypeId = roomTypeId;
    }

    public String getSurchargeType() {
        return surchargeType;
    }

    public void setSurchargeType(String surchargeType) {
        this.surchargeType = surchargeType;
    }

    public LocalTime getTimeFrom() {
        return timeFrom;
    }

    public void setTimeFrom(LocalTime timeFrom) {
        this.timeFrom = timeFrom;
    }

    public LocalTime getTimeTo() {
        return timeTo;
    }

    public void setTimeTo(LocalTime timeTo) {
        this.timeTo = timeTo;
    }

    public Integer getMinSafeTime() {
        return minSafeTime;
    }

    public void setMinSafeTime(Integer minSafeTime) {
        this.minSafeTime = minSafeTime;
    }

    public BigDecimal getPenaltyPercent() {
        return penaltyPercent;
    }

    public void setPenaltyPercent(BigDecimal penaltyPercent) {
        this.penaltyPercent = penaltyPercent;
    }

    public LocalDateTime getValidFrom() {
        return validFrom;
    }

    public void setValidFrom(LocalDateTime validFrom) {
        this.validFrom = validFrom;
    }

    public LocalDateTime getValidTo() {
        return validTo;
    }

    public void setValidTo(LocalDateTime validTo) {
        this.validTo = validTo;
    }
}
