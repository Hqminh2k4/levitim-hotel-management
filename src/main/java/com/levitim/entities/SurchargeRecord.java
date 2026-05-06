package com.levitim.entities;

import java.time.LocalDateTime;

public class SurchargeRecord {
    private String surchargeId;
    private String reservationDetailId;
    private LocalDateTime createdAt;
    private String createdByStaffId;
    private String remarks;

    public SurchargeRecord() {
    }

    public SurchargeRecord(String surchargeId, String reservationDetailId, LocalDateTime createdAt, String createdByStaffId, String remarks) {
        this.surchargeId = surchargeId;
        this.reservationDetailId = reservationDetailId;
        this.createdAt = createdAt;
        this.createdByStaffId = createdByStaffId;
        this.remarks = remarks;
    }

    public String getSurchargeId() {
        return surchargeId;
    }

    public void setSurchargeId(String surchargeId) {
        this.surchargeId = surchargeId;
    }

    public String getReservationDetailId() {
        return reservationDetailId;
    }

    public void setReservationDetailId(String reservationDetailId) {
        this.reservationDetailId = reservationDetailId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getCreatedByStaffId() {
        return createdByStaffId;
    }

    public void setCreatedByStaffId(String createdByStaffId) {
        this.createdByStaffId = createdByStaffId;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }
}
