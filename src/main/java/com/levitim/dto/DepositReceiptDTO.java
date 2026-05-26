package com.levitim.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class DepositReceiptDTO {
    /**
     * Một dòng cọc dự kiến theo {@link com.levitim.entities.ReservationDetail} trước khi xác nhận thanh toán.
     */
    public record DepositDraftLine(String reservationDetailId, BigDecimal expectedAmount) {
    }

    /**
     * Một phiếu thu cọc gắn {@code ReservationDetail} (dùng khi hoàn tiền theo từng receipt).
     */
    public record DepositReceiptSlice(String receiptId, BigDecimal depositAmount, boolean bankTransfer) {
    }

    public static class PendingDepositRowDto {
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

    public record DocumentDepositReceiptRow(
            String receiptId,
            String reservationDetailId,
            String reservationId,
            BigDecimal depositAmount,
            LocalDateTime paymentTime,
            String paymentMethodLabel,
            String staffId
    ) {
    }
}
