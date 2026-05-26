package com.levitim.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class RefundReceipt {
    private String refundId;
    private String staffId;
    private String shiftRecordId;
    private String receiptId;
    private BigDecimal refundAmount;
    private LocalDateTime refundDate;
    private Boolean refundMethod;
    private String remarks;

    public RefundReceipt() {
    }

    public RefundReceipt(String refundId, String staffId, String shiftRecordId, String receiptId, BigDecimal refundAmount, LocalDateTime refundDate, Boolean refundMethod, String remarks) {
        this.refundId = refundId;
        this.staffId = staffId;
        this.shiftRecordId = shiftRecordId;
        this.receiptId = receiptId;
        this.refundAmount = refundAmount;
        this.refundDate = refundDate;
        this.refundMethod = refundMethod;
        this.remarks = remarks;
    }

    public String getRefundId() {
        return refundId;
    }

    public void setRefundId(String refundId) {
        this.refundId = refundId;
    }

    public String getStaffId() {
        return staffId;
    }

    public void setStaffId(String staffId) {
        this.staffId = staffId;
    }

    public String getShiftRecordId() {
        return shiftRecordId;
    }

    public void setShiftRecordId(String shiftRecordId) {
        this.shiftRecordId = shiftRecordId;
    }

    public String getReceiptId() {
        return receiptId;
    }

    public void setReceiptId(String receiptId) {
        this.receiptId = receiptId;
    }

    public BigDecimal getRefundAmount() {
        return refundAmount;
    }

    public void setRefundAmount(BigDecimal refundAmount) {
        this.refundAmount = refundAmount;
    }

    public LocalDateTime getRefundDate() {
        return refundDate;
    }

    public void setRefundDate(LocalDateTime refundDate) {
        this.refundDate = refundDate;
    }

    public Boolean getRefundMethod() {
        return refundMethod;
    }

    public void setRefundMethod(Boolean refundMethod) {
        this.refundMethod = refundMethod;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }
}
