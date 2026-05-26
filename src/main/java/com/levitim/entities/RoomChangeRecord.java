package com.levitim.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class RoomChangeRecord {
    private String recordId;
    private String reservationDetailId;
    private String oldRoomId;
    private String newRoomId;
    private BigDecimal oldUnitPrice;
    private BigDecimal newUnitPrice;
    private String remarks;
    private LocalDateTime effectiveFrom;
    private LocalDateTime createdAt;
    private String staffId;

    public RoomChangeRecord() {
    }

    public RoomChangeRecord(String recordId, String reservationDetailId, String oldRoomId, String newRoomId, BigDecimal oldUnitPrice, BigDecimal newUnitPrice, String remarks, LocalDateTime effectiveFrom, LocalDateTime createdAt, String staffId) {
        this.recordId = recordId;
        this.reservationDetailId = reservationDetailId;
        this.oldRoomId = oldRoomId;
        this.newRoomId = newRoomId;
        this.oldUnitPrice = oldUnitPrice;
        this.newUnitPrice = newUnitPrice;
        this.remarks = remarks;
        this.effectiveFrom = effectiveFrom;
        this.createdAt = createdAt;
        this.staffId = staffId;
    }

    public String getRecordId() {
        return recordId;
    }

    public void setRecordId(String recordId) {
        this.recordId = recordId;
    }

    public String getReservationDetailId() {
        return reservationDetailId;
    }

    public void setReservationDetailId(String reservationDetailId) {
        this.reservationDetailId = reservationDetailId;
    }

    public String getOldRoomId() {
        return oldRoomId;
    }

    public void setOldRoomId(String oldRoomId) {
        this.oldRoomId = oldRoomId;
    }

    public String getNewRoomId() {
        return newRoomId;
    }

    public void setNewRoomId(String newRoomId) {
        this.newRoomId = newRoomId;
    }

    public BigDecimal getOldUnitPrice() {
        return oldUnitPrice;
    }

    public void setOldUnitPrice(BigDecimal oldUnitPrice) {
        this.oldUnitPrice = oldUnitPrice;
    }

    public BigDecimal getNewUnitPrice() {
        return newUnitPrice;
    }

    public void setNewUnitPrice(BigDecimal newUnitPrice) {
        this.newUnitPrice = newUnitPrice;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public LocalDateTime getEffectiveFrom() {
        return effectiveFrom;
    }

    public void setEffectiveFrom(LocalDateTime effectiveFrom) {
        this.effectiveFrom = effectiveFrom;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getStaffId() {
        return staffId;
    }

    public void setStaffId(String staffId) {
        this.staffId = staffId;
    }
}
