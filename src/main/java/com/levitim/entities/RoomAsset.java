package com.levitim.entities;

import java.math.BigDecimal;

public class RoomAsset {
    private String assetId;
    private String assetName;
    private String descriptionText;
    private BigDecimal compensationPrice;
    private String roomId;
    private String conditionStatus;
    private Boolean isActive;

    public RoomAsset() {
    }

    public RoomAsset(String assetId, String assetName, String descriptionText, BigDecimal compensationPrice, String roomId, String conditionStatus, Boolean isActive) {
        this.assetId = assetId;
        this.assetName = assetName;
        this.descriptionText = descriptionText;
        this.compensationPrice = compensationPrice;
        this.roomId = roomId;
        this.conditionStatus = conditionStatus;
        this.isActive = isActive;
    }

    public String getAssetId() {
        return assetId;
    }

    public void setAssetId(String assetId) {
        this.assetId = assetId;
    }

    public String getAssetName() {
        return assetName;
    }

    public void setAssetName(String assetName) {
        this.assetName = assetName;
    }

    public String getDescriptionText() {
        return descriptionText;
    }

    public void setDescriptionText(String descriptionText) {
        this.descriptionText = descriptionText;
    }

    public BigDecimal getCompensationPrice() {
        return compensationPrice;
    }

    public void setCompensationPrice(BigDecimal compensationPrice) {
        this.compensationPrice = compensationPrice;
    }

    public String getRoomId() {
        return roomId;
    }

    public void setRoomId(String roomId) {
        this.roomId = roomId;
    }

    public String getConditionStatus() {
        return conditionStatus;
    }

    public void setConditionStatus(String conditionStatus) {
        this.conditionStatus = conditionStatus;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }
}
