package com.levitim.dto.booking;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public class PendingDepositRowDto {
    private final String reservationDetailId;
    private final String reservationId;
    private final String roomId;
    private final String bookingType;
    private final String statusReservationDetail;
    private final BigDecimal actualRentalPrice;
    private final Boolean rentalType;
    private final BigDecimal totalDepositCollected;
    private final LocalDateTime bookingDate;
    private final LocalDateTime expectedCheckIn;
    private final LocalDateTime expectedCheckOut;
    /** From {@code Room.roomName}; may be null if join missing. */
    private final String roomName;
    /** Representative guest full name for this reservation detail (leader first). */
    private final String representativeGuestName;
    /** Representative guest phone for lookup; may be null if join missing. */
    private final String representativeGuestPhone;

    public PendingDepositRowDto(String reservationDetailId,
                                String reservationId,
                                String roomId,
                                String bookingType,
                                String statusReservationDetail,
                                BigDecimal actualRentalPrice,
                                Boolean rentalType,
                                BigDecimal totalDepositCollected,
                                LocalDateTime bookingDate,
                                LocalDateTime expectedCheckIn,
                                LocalDateTime expectedCheckOut,
                                String roomName,
                                String representativeGuestName,
                                String representativeGuestPhone) {
        this.reservationDetailId = reservationDetailId;
        this.reservationId = reservationId;
        this.roomId = roomId;
        this.bookingType = bookingType;
        this.statusReservationDetail = statusReservationDetail;
        this.actualRentalPrice = actualRentalPrice;
        this.rentalType = rentalType;
        this.totalDepositCollected = totalDepositCollected;
        this.bookingDate = bookingDate;
        this.expectedCheckIn = expectedCheckIn;
        this.expectedCheckOut = expectedCheckOut;
        this.roomName = roomName;
        this.representativeGuestName = representativeGuestName;
        this.representativeGuestPhone = representativeGuestPhone;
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

    public Boolean getRentalType() {
        return rentalType;
    }

    public BigDecimal getTotalDepositCollected() {
        return totalDepositCollected;
    }

    public BigDecimal getTotalRoomCharge() {
        if (actualRentalPrice == null) {
            return null;
        }
        long units = billableUnits();
        return actualRentalPrice.multiply(BigDecimal.valueOf(units));
    }

    public long getBillableUnits() {
        return billableUnits();
    }

    public String getBillableUnitLabelVi() {
        return Boolean.TRUE.equals(rentalType) ? "giờ" : "đêm";
    }

    private long billableUnits() {
        if (expectedCheckIn == null || expectedCheckOut == null || !expectedCheckOut.isAfter(expectedCheckIn)) {
            return 1;
        }
        if (Boolean.TRUE.equals(rentalType)) {
            long minutes = Duration.between(expectedCheckIn, expectedCheckOut).toMinutes();
            return Math.max(2, (minutes + 59) / 60);
        }
        long days = ChronoUnit.DAYS.between(expectedCheckIn.toLocalDate(), expectedCheckOut.toLocalDate());
        return Math.max(1, days);
    }

    public LocalDateTime getBookingDate() {
        return bookingDate;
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

    public String getRepresentativeGuestPhone() {
        return representativeGuestPhone;
    }
}
