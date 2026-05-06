package com.levitim.entities;

import java.time.LocalDateTime;

public class Reservation {
    private String reservationId;
    private LocalDateTime bookingDate;
    private String staffId;
    private LocalDateTime expectedCheckIn;
    private LocalDateTime expectedCheckOut;
    private Integer adultCount;
    private String remarks;
    private String bookingType;
    private String statusReservation;

    public Reservation() {
    }

    public Reservation(String reservationId, LocalDateTime bookingDate, String staffId, LocalDateTime expectedCheckIn, LocalDateTime expectedCheckOut, Integer adultCount, String remarks, String bookingType, String statusReservation) {
        this.reservationId = reservationId;
        this.bookingDate = bookingDate;
        this.staffId = staffId;
        this.expectedCheckIn = expectedCheckIn;
        this.expectedCheckOut = expectedCheckOut;
        this.adultCount = adultCount;
        this.remarks = remarks;
        this.bookingType = bookingType;
        this.statusReservation = statusReservation;
    }

    public String getReservationId() {
        return reservationId;
    }

    public void setReservationId(String reservationId) {
        this.reservationId = reservationId;
    }

    public LocalDateTime getBookingDate() {
        return bookingDate;
    }

    public void setBookingDate(LocalDateTime bookingDate) {
        this.bookingDate = bookingDate;
    }

    public String getStaffId() {
        return staffId;
    }

    public void setStaffId(String staffId) {
        this.staffId = staffId;
    }

    public LocalDateTime getExpectedCheckIn() {
        return expectedCheckIn;
    }

    public void setExpectedCheckIn(LocalDateTime expectedCheckIn) {
        this.expectedCheckIn = expectedCheckIn;
    }

    public LocalDateTime getExpectedCheckOut() {
        return expectedCheckOut;
    }

    public void setExpectedCheckOut(LocalDateTime expectedCheckOut) {
        this.expectedCheckOut = expectedCheckOut;
    }

    public Integer getAdultCount() {
        return adultCount;
    }

    public void setAdultCount(Integer adultCount) {
        this.adultCount = adultCount;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public String getBookingType() {
        return bookingType;
    }

    public void setBookingType(String bookingType) {
        this.bookingType = bookingType;
    }

    public String getStatusReservation() {
        return statusReservation;
    }

    public void setStatusReservation(String statusReservation) {
        this.statusReservation = statusReservation;
    }
}
