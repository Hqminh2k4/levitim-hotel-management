package com.levitim.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class CashFloatConfig {
    private String configId;
    private BigDecimal floatAmount;
    private LocalDateTime validFrom;
    private LocalDateTime validTo;
    private String remarks;

    public CashFloatConfig() {
    }

    public CashFloatConfig(String configId, BigDecimal floatAmount, LocalDateTime validFrom, LocalDateTime validTo, String remarks) {
        this.configId = configId;
        this.floatAmount = floatAmount;
        this.validFrom = validFrom;
        this.validTo = validTo;
        this.remarks = remarks;
    }

    public String getConfigId() {
        return configId;
    }

    public void setConfigId(String configId) {
        this.configId = configId;
    }

    public BigDecimal getFloatAmount() {
        return floatAmount;
    }

    public void setFloatAmount(BigDecimal floatAmount) {
        this.floatAmount = floatAmount;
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

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }
}
