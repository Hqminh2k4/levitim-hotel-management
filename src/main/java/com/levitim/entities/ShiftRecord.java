package com.levitim.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ShiftRecord {
    private String recordId;
    private String shiftId;
    private String staffId;
    private LocalDateTime workingDate;
    private String floatConfigId;
    private LocalDateTime actualOpenTime;
    private LocalDateTime actualCloseTime;
    private BigDecimal cashCollected;
    private BigDecimal transferCollected;
    private BigDecimal transferPaidOut;
    private String remarks;
    private Boolean isVaulted;

    public ShiftRecord() {
    }

    public ShiftRecord(String recordId, String shiftId, String staffId, LocalDateTime workingDate, String floatConfigId, LocalDateTime actualOpenTime, LocalDateTime actualCloseTime, BigDecimal cashCollected, BigDecimal transferCollected, BigDecimal transferPaidOut, String remarks, Boolean isVaulted) {
        this.recordId = recordId;
        this.shiftId = shiftId;
        this.staffId = staffId;
        this.workingDate = workingDate;
        this.floatConfigId = floatConfigId;
        this.actualOpenTime = actualOpenTime;
        this.actualCloseTime = actualCloseTime;
        this.cashCollected = cashCollected;
        this.transferCollected = transferCollected;
        this.transferPaidOut = transferPaidOut;
        this.remarks = remarks;
        this.isVaulted = isVaulted;
    }
    public String getRecordId() {
        return recordId;
    }

    public void setRecordId(String recordId) {
        this.recordId = recordId;
    }

    public String getShiftId() {
        return shiftId;
    }

    public void setShiftId(String shiftId) {
        this.shiftId = shiftId;
    }

    public String getStaffId() {
        return staffId;
    }

    public void setStaffId(String staffId) {
        this.staffId = staffId;
    }

    public LocalDateTime getWorkingDate() {
        return workingDate;
    }

    public void setWorkingDate(LocalDateTime workingDate) {
        this.workingDate = workingDate;
    }

    public String getFloatConfigId() {
        return floatConfigId;
    }

    public void setFloatConfigId(String floatConfigId) {
        this.floatConfigId = floatConfigId;
    }

    public LocalDateTime getActualOpenTime() {
        return actualOpenTime;
    }

    public void setActualOpenTime(LocalDateTime actualOpenTime) {
        this.actualOpenTime = actualOpenTime;
    }

    public LocalDateTime getActualCloseTime() {
        return actualCloseTime;
    }

    public void setActualCloseTime(LocalDateTime actualCloseTime) {
        this.actualCloseTime = actualCloseTime;
    }

    public BigDecimal getCashCollected() {
        return cashCollected;
    }

    public void setCashCollected(BigDecimal cashCollected) {
        this.cashCollected = cashCollected;
    }

    public BigDecimal getTransferCollected() {
        return transferCollected;
    }

    public void setTransferCollected(BigDecimal transferCollected) {
        this.transferCollected = transferCollected;
    }

    public BigDecimal getTransferPaidOut() {
        return transferPaidOut;
    }

    public void setTransferPaidOut(BigDecimal transferPaidOut) {
        this.transferPaidOut = transferPaidOut;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public Boolean getIsVaulted() {
        return isVaulted;
    }

    public void setIsVaulted(Boolean isVaulted) {
        this.isVaulted = isVaulted;
    }

}
