package com.levitim.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class StayExtension {
    private String extensionId;
    private String reservationDetailId;
    private LocalDateTime oldCheckOutTime;
    private LocalDateTime newCheckOutTime;
    private BigDecimal oldPrice;
    private BigDecimal newPrice;
    private LocalDateTime createdAt;
    private String createdByStaffId;
    private String remarks;

    public StayExtension() {
    }

    public StayExtension(String extensionId, String reservationDetailId, LocalDateTime oldCheckOutTime, LocalDateTime newCheckOutTime, BigDecimal oldPrice, BigDecimal newPrice, LocalDateTime createdAt, String createdByStaffId, String remarks) {
        this.extensionId = extensionId;
        this.reservationDetailId = reservationDetailId;
        this.oldCheckOutTime = oldCheckOutTime;
        this.newCheckOutTime = newCheckOutTime;
        this.oldPrice = oldPrice;
        this.newPrice = newPrice;
        this.createdAt = createdAt;
        this.createdByStaffId = createdByStaffId;
        this.remarks = remarks;
    }

    public String getExtensionId() {
        return extensionId;
    }

    public void setExtensionId(String extensionId) {
        this.extensionId = extensionId;
    }

    public String getReservationDetailId() {
        return reservationDetailId;
    }

    public void setReservationDetailId(String reservationDetailId) {
        this.reservationDetailId = reservationDetailId;
    }

    public LocalDateTime getOldCheckOutTime() {
        return oldCheckOutTime;
    }

    public void setOldCheckOutTime(LocalDateTime oldCheckOutTime) {
        this.oldCheckOutTime = oldCheckOutTime;
    }

    public LocalDateTime getNewCheckOutTime() {
        return newCheckOutTime;
    }

    public void setNewCheckOutTime(LocalDateTime newCheckOutTime) {
        this.newCheckOutTime = newCheckOutTime;
    }

    public BigDecimal getOldPrice() {
        return oldPrice;
    }

    public void setOldPrice(BigDecimal oldPrice) {
        this.oldPrice = oldPrice;
    }

    public BigDecimal getNewPrice() {
        return newPrice;
    }

    public void setNewPrice(BigDecimal newPrice) {
        this.newPrice = newPrice;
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
