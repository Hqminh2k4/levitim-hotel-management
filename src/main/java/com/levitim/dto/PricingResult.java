package com.levitim.dto;

public class PricingResult {
    private long totalAmount;
    private long baseRoomPrice;
    private long surchargeAmount;
    private String breakdownInfo;

    public PricingResult() {
    }

    public PricingResult(long totalAmount, long baseRoomPrice, long surchargeAmount, String breakdownInfo) {
        this.totalAmount = totalAmount;
        this.baseRoomPrice = baseRoomPrice;
        this.surchargeAmount = surchargeAmount;
        this.breakdownInfo = breakdownInfo;
    }

    public long getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(long totalAmount) {
        this.totalAmount = totalAmount;
    }

    public long getBaseRoomPrice() {
        return baseRoomPrice;
    }

    public void setBaseRoomPrice(long baseRoomPrice) {
        this.baseRoomPrice = baseRoomPrice;
    }

    public long getSurchargeAmount() {
        return surchargeAmount;
    }

    public void setSurchargeAmount(long surchargeAmount) {
        this.surchargeAmount = surchargeAmount;
    }

    public String getBreakdownInfo() {
        return breakdownInfo;
    }

    public void setBreakdownInfo(String breakdownInfo) {
        this.breakdownInfo = breakdownInfo;
    }
}
