package com.levitim.entities;

import java.time.LocalTime;

public class Shift {
    private String shiftId;
    private LocalTime startTime;
    private LocalTime endTime;
    private Boolean isActive;

    public Shift() {
    }

    public Shift(String shiftId, LocalTime startTime, LocalTime endTime, Boolean isActive) {
        this.shiftId = shiftId;
        this.startTime = startTime;
        this.endTime = endTime;
        this.isActive = isActive;
    }

    public String getShiftId() {
        return shiftId;
    }

    public void setShiftId(String shiftId) {
        this.shiftId = shiftId;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public void setIsActive(Boolean isActive) {
        this.isActive = isActive;
    }
}
