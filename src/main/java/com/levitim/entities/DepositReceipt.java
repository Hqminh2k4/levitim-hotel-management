package com.levitim.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class DepositReceipt {
    private String receiptId;
    private String staffId;
    private String shiftRecordId;
    private String reservationDetailId;
    private BigDecimal depositAmount;
    private LocalDateTime paymentTime;
    private Boolean paymentMethod;
    private String remarks;

    public DepositReceipt() {
    }

    public DepositReceipt(String receiptId, String staffId, String shiftRecordId, String reservationDetailId, BigDecimal depositAmount, LocalDateTime paymentTime, Boolean paymentMethod, String remarks) {
        this.receiptId = receiptId;
        this.staffId = staffId;
        this.shiftRecordId = shiftRecordId;
        this.reservationDetailId = reservationDetailId;
        this.depositAmount = depositAmount;
        this.paymentTime = paymentTime;
        this.paymentMethod = paymentMethod;
        this.remarks = remarks;
    }

    public String getReceiptId() {
        return receiptId;
    }

    public void setReceiptId(String receiptId) {
        this.receiptId = receiptId;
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

    public String getReservationDetailId() {
        return reservationDetailId;
    }

    public void setReservationDetailId(String reservationDetailId) {
        this.reservationDetailId = reservationDetailId;
    }

    public BigDecimal getDepositAmount() {
        return depositAmount;
    }

    public void setDepositAmount(BigDecimal depositAmount) {
        this.depositAmount = depositAmount;
    }

    public LocalDateTime getPaymentTime() {
        return paymentTime;
    }

    public void setPaymentTime(LocalDateTime paymentTime) {
        this.paymentTime = paymentTime;
    }

    public Boolean getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(Boolean paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }
}
