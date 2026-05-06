package com.levitim.entities;

import java.math.BigDecimal;

public class DamageSurchargeDetail {
    private String detailId;
    private String surchargeId;
    private String assetId;
    private Integer quantity;
    private BigDecimal unitPrice;

    public DamageSurchargeDetail() {
    }

    public DamageSurchargeDetail(String detailId, String surchargeId, String assetId, Integer quantity, BigDecimal unitPrice) {
        this.detailId = detailId;
        this.surchargeId = surchargeId;
        this.assetId = assetId;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    public String getDetailId() {
        return detailId;
    }

    public void setDetailId(String detailId) {
        this.detailId = detailId;
    }

    public String getSurchargeId() {
        return surchargeId;
    }

    public void setSurchargeId(String surchargeId) {
        this.surchargeId = surchargeId;
    }

    public String getAssetId() {
        return assetId;
    }

    public void setAssetId(String assetId) {
        this.assetId = assetId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }
}
