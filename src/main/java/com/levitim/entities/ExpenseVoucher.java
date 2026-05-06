package com.levitim.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ExpenseVoucher {
    private String voucherId;
    private String shiftRecordId;
    private BigDecimal expenseAmount;
    private LocalDateTime expenseDate;
    private String remarks;

    public ExpenseVoucher() {
    }

    public ExpenseVoucher(String voucherId, String shiftRecordId, BigDecimal expenseAmount, LocalDateTime expenseDate, String remarks) {
        this.voucherId = voucherId;
        this.shiftRecordId = shiftRecordId;
        this.expenseAmount = expenseAmount;
        this.expenseDate = expenseDate;
        this.remarks = remarks;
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
}
