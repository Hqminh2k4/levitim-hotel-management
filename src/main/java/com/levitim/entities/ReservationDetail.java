package com.levitim.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ReservationDetail {
    private String detailId;
    private String reservationId;
    private String roomId;
    private BigDecimal actualRentalPrice;
    private Boolean rentalType;
    private String statusRD;
    private LocalDateTime actualCheckInTime;
    private LocalDateTime actualCheckOutTime;

    public ReservationDetail() {
    }

    public ReservationDetail(String detailId, String reservationId, String roomId, BigDecimal actualRentalPrice, Boolean rentalType, String statusRD, LocalDateTime actualCheckInTime, LocalDateTime actualCheckOutTime) {
        this.detailId = detailId;
        this.reservationId = reservationId;
        this.roomId = roomId;
        this.actualRentalPrice = actualRentalPrice;
        this.rentalType = rentalType;
        this.statusRD = statusRD;
        this.actualCheckInTime = actualCheckInTime;
        this.actualCheckOutTime = actualCheckOutTime;
    }

    public String getDetailId() {
        return detailId;
    }

    public void setDetailId(String detailId) {
        this.detailId = detailId;
    }

    public String getReservationId() {
        return reservationId;
    }

    public void setReservationId(String reservationId) {
        this.reservationId = reservationId;
    }

    public String getRoomId() {
        return roomId;
    }

    public void setRoomId(String roomId) {
        this.roomId = roomId;
    }

    public BigDecimal getActualRentalPrice() {
        return actualRentalPrice;
    }

    public void setActualRentalPrice(BigDecimal actualRentalPrice) {
        this.actualRentalPrice = actualRentalPrice;
    }

    public Boolean getRentalType() {
        return rentalType;
    }

    public void setRentalType(Boolean rentalType) {
        this.rentalType = rentalType;
    }

    public String getStatusRD() {
        return statusRD;
    }

    public void setStatusRD(String statusRD) {
        this.statusRD = statusRD;
    }

    public LocalDateTime getActualCheckInTime() {
        return actualCheckInTime;
    }

    public void setActualCheckInTime(LocalDateTime actualCheckInTime) {
        this.actualCheckInTime = actualCheckInTime;
    }

    public LocalDateTime getActualCheckOutTime() {
        return actualCheckOutTime;
    }

    public void setActualCheckOutTime(LocalDateTime actualCheckOutTime) {
        this.actualCheckOutTime = actualCheckOutTime;
    }
}
