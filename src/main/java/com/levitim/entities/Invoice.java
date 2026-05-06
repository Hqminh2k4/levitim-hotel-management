package com.levitim.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Invoice {
    private String invoiceId;
    private LocalDateTime issueDate;
    private String shiftRecordId;
    private String reservationId;
    private LocalDateTime paymentDate;
    private String promoCode;
    private BigDecimal totalRoomCharge;
    private BigDecimal totalServiceCharge;
    private BigDecimal totalSurcharge;
    private BigDecimal totalDiscount;
    private BigDecimal totalDepositCollected;
    private BigDecimal totalRefunded;
    private BigDecimal netPayableAmount;
    private Boolean paymentMethod;
    private String remarks;

    public Invoice() {
    }

    public Invoice(String invoiceId, LocalDateTime issueDate, String shiftRecordId, String reservationId, LocalDateTime paymentDate, String promoCode, BigDecimal totalRoomCharge, BigDecimal totalServiceCharge, BigDecimal totalSurcharge, BigDecimal totalDiscount, BigDecimal totalDepositCollected, BigDecimal totalRefunded, BigDecimal netPayableAmount, Boolean paymentMethod, String remarks) {
        this.invoiceId = invoiceId;
        this.issueDate = issueDate;
        this.shiftRecordId = shiftRecordId;
        this.reservationId = reservationId;
        this.paymentDate = paymentDate;
        this.promoCode = promoCode;
        this.totalRoomCharge = totalRoomCharge;
        this.totalServiceCharge = totalServiceCharge;
        this.totalSurcharge = totalSurcharge;
        this.totalDiscount = totalDiscount;
        this.totalDepositCollected = totalDepositCollected;
        this.totalRefunded = totalRefunded;
        this.netPayableAmount = netPayableAmount;
        this.paymentMethod = paymentMethod;
        this.remarks = remarks;
    }

    public String getInvoiceId() {
        return invoiceId;
    }

    public void setInvoiceId(String invoiceId) {
        this.invoiceId = invoiceId;
    }

    public LocalDateTime getIssueDate() {
        return issueDate;
    }

    public void setIssueDate(LocalDateTime issueDate) {
        this.issueDate = issueDate;
    }

    public String getShiftRecordId() {
        return shiftRecordId;
    }

    public void setShiftRecordId(String shiftRecordId) {
        this.shiftRecordId = shiftRecordId;
    }

    public String getReservationId() {
        return reservationId;
    }

    public void setReservationId(String reservationId) {
        this.reservationId = reservationId;
    }

    public LocalDateTime getPaymentDate() {
        return paymentDate;
    }

    public void setPaymentDate(LocalDateTime paymentDate) {
        this.paymentDate = paymentDate;
    }

    public String getPromoCode() {
        return promoCode;
    }

    public void setPromoCode(String promoCode) {
        this.promoCode = promoCode;
    }

    public BigDecimal getTotalRoomCharge() {
        return totalRoomCharge;
    }

    public void setTotalRoomCharge(BigDecimal totalRoomCharge) {
        this.totalRoomCharge = totalRoomCharge;
    }

    public BigDecimal getTotalServiceCharge() {
        return totalServiceCharge;
    }

    public void setTotalServiceCharge(BigDecimal totalServiceCharge) {
        this.totalServiceCharge = totalServiceCharge;
    }

    public BigDecimal getTotalSurcharge() {
        return totalSurcharge;
    }

    public void setTotalSurcharge(BigDecimal totalSurcharge) {
        this.totalSurcharge = totalSurcharge;
    }

    public BigDecimal getTotalDiscount() {
        return totalDiscount;
    }

    public void setTotalDiscount(BigDecimal totalDiscount) {
        this.totalDiscount = totalDiscount;
    }

    public BigDecimal getTotalDepositCollected() {
        return totalDepositCollected;
    }

    public void setTotalDepositCollected(BigDecimal totalDepositCollected) {
        this.totalDepositCollected = totalDepositCollected;
    }

    public BigDecimal getTotalRefunded() {
        return totalRefunded;
    }

    public void setTotalRefunded(BigDecimal totalRefunded) {
        this.totalRefunded = totalRefunded;
    }

    public BigDecimal getNetPayableAmount() {
        return netPayableAmount;
    }

    public void setNetPayableAmount(BigDecimal netPayableAmount) {
        this.netPayableAmount = netPayableAmount;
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
