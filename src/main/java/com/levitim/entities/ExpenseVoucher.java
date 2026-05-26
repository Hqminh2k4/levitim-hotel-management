package com.levitim.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ExpenseVoucher {
    private String voucherId;
    private String shiftRecordId;
    private BigDecimal expenseAmount;
    private LocalDateTime expenseDate;
    private String remarks;
    private String approvalStatus;
    private String approvedByStaffId;
    private LocalDateTime approvedAt;
    private String approvalRemarks;

    public ExpenseVoucher() {
    }

    public ExpenseVoucher(String voucherId, String shiftRecordId, BigDecimal expenseAmount, LocalDateTime expenseDate, String remarks) {
        this.voucherId = voucherId;
        this.shiftRecordId = shiftRecordId;
        this.expenseAmount = expenseAmount;
        this.expenseDate = expenseDate;
        this.remarks = remarks;
        this.approvalStatus = "Pending";
    }

    public String getVoucherId() {
        return voucherId;
    }

    public void setVoucherId(String voucherId) {
        this.voucherId = voucherId;
    }

    public String getShiftRecordId() {
        return shiftRecordId;
    }

    public void setShiftRecordId(String shiftRecordId) {
        this.shiftRecordId = shiftRecordId;
    }

    public BigDecimal getExpenseAmount() {
        return expenseAmount;
    }

    public void setExpenseAmount(BigDecimal expenseAmount) {
        this.expenseAmount = expenseAmount;
    }

    public LocalDateTime getExpenseDate() {
        return expenseDate;
    }

    public void setExpenseDate(LocalDateTime expenseDate) {
        this.expenseDate = expenseDate;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public String getApprovalStatus() {
        return approvalStatus;
    }

    public void setApprovalStatus(String approvalStatus) {
        this.approvalStatus = approvalStatus;
    }

    public String getApprovedByStaffId() {
        return approvedByStaffId;
    }

    public void setApprovedByStaffId(String approvedByStaffId) {
        this.approvedByStaffId = approvedByStaffId;
    }

    public LocalDateTime getApprovedAt() {
        return approvedAt;
    }

    public void setApprovedAt(LocalDateTime approvedAt) {
        this.approvedAt = approvedAt;
    }

    public String getApprovalRemarks() {
        return approvalRemarks;
    }

    public void setApprovalRemarks(String approvalRemarks) {
        this.approvalRemarks = approvalRemarks;
    }
}
