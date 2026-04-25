package com.levitim.dto;

public class ExtensionOption {
    private double totalHours;
    private boolean exceedsLimit;
    private long hourlyOptionPrice;
    private long overnightOptionPrice;
    private String note;

    public ExtensionOption() {
    }

    public ExtensionOption(double totalHours, boolean exceedsLimit, long hourlyOptionPrice, long overnightOptionPrice, String note) {
        this.totalHours = totalHours;
        this.exceedsLimit = exceedsLimit;
        this.hourlyOptionPrice = hourlyOptionPrice;
        this.overnightOptionPrice = overnightOptionPrice;
        this.note = note;
    }

    public double getTotalHours() {
        return totalHours;
    }

    public void setTotalHours(double totalHours) {
        this.totalHours = totalHours;
    }

    public boolean isExceedsLimit() {
        return exceedsLimit;
    }

    public void setExceedsLimit(boolean exceedsLimit) {
        this.exceedsLimit = exceedsLimit;
    }

    public long getHourlyOptionPrice() {
        return hourlyOptionPrice;
    }

    public void setHourlyOptionPrice(long hourlyOptionPrice) {
        this.hourlyOptionPrice = hourlyOptionPrice;
    }

    public long getOvernightOptionPrice() {
        return overnightOptionPrice;
    }

    public void setOvernightOptionPrice(long overnightOptionPrice) {
        this.overnightOptionPrice = overnightOptionPrice;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
