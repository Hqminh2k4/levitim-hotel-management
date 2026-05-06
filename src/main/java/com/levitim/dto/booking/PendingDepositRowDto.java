package com.levitim.dto.booking;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PendingDepositRowDto {
    private final String reservationDetailId;
    private final String reservationId;
    private final String roomId;
    private final String bookingType;
    private final String statusReservationDetail;
    private final BigDecimal actualRentalPrice;
    private final BigDecimal totalDepositCollected;
    private final LocalDateTime expectedCheckIn;
    private final LocalDateTime expectedCheckOut;
    /** From {@code Room.roomName}; may be null if join missing. */
    private final String roomName;
    /** Representative guest full name for this reservation detail (leader first). */
    private final String representativeGuestName;

    public PendingDepositRowDto(String reservationDetailId,
                                String reservationId,
                                String roomId,
                                String bookingType,
                                String statusReservationDetail,
                                BigDecimal actualRentalPrice,
                                BigDecimal totalDepositCollected,
                                LocalDateTime expectedCheckIn,
                                LocalDateTime expectedCheckOut,
                                String roomName,
                                String representativeGuestName) {
        this.reservationDetailId = reservationDetailId;
        this.reservationId = reservationId;
        this.roomId = roomId;
        this.bookingType = bookingType;
        this.statusReservationDetail = statusReservationDetail;
        this.actualRentalPrice = actualRentalPrice;
        this.totalDepositCollected = totalDepositCollected;
        this.expectedCheckIn = expectedCheckIn;
        this.expectedCheckOut = expectedCheckOut;
        this.roomName = roomName;
        this.representativeGuestName = representativeGuestName;
    }

    public String getReservationDetailId() {
        return reservationDetailId;
    }

    public String getReservationId() {
        return reservationId;
    }

    public String getRoomId() {
        return roomId;
    }

    public String getBookingType() {
        return bookingType;
    }

    public String getStatusReservationDetail() {
        return statusReservationDetail;
    }

    public BigDecimal getActualRentalPrice() {
        return actualRentalPrice;
    }

    public BigDecimal getTotalDepositCollected() {
        return totalDepositCollected;
    }

    public LocalDateTime getExpectedCheckIn() {
        return expectedCheckIn;
    }

    public LocalDateTime getExpectedCheckOut() {
        return expectedCheckOut;
    }

    public String getRoomName() {
        return roomName;
    }

    public String getRepresentativeGuestName() {
        return representativeGuestName;
    }
}
