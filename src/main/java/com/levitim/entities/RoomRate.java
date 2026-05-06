package com.levitim.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class RoomRate {
    private String rateId;
    private String roomTypeId;
    private Boolean rentalType;
    private BigDecimal basePrice;
    private LocalDateTime validFrom;
    private LocalDateTime validTo;

    public RoomRate() {
    }

    public RoomRate(String rateId, String roomTypeId, Boolean rentalType, BigDecimal basePrice, LocalDateTime validFrom, LocalDateTime validTo) {
        this.rateId = rateId;
        this.roomTypeId = roomTypeId;
        this.rentalType = rentalType;
        this.basePrice = basePrice;
        this.validFrom = validFrom;
        this.validTo = validTo;
    }

    public String getRateId() {
        return rateId;
    }

    public void setRateId(String rateId) {
        this.rateId = rateId;
    }

    public String getRoomTypeId() {
        return roomTypeId;
    }

    public void setRoomTypeId(String roomTypeId) {
        this.roomTypeId = roomTypeId;
    }

    public Boolean getRentalType() {
        return rentalType;
    }

    public void setRentalType(Boolean rentalType) {
        this.rentalType = rentalType;
    }

    public BigDecimal getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(BigDecimal basePrice) {
        this.basePrice = basePrice;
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
}
