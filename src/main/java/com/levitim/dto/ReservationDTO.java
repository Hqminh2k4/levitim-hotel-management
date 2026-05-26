package com.levitim.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

public final class ReservationDTO {
    /**
     * Ước tính tiền phòng cho form đặt (đọc giá theo loại phòng / RoomRate), không ghi DB.
     * Cọc 50% chỉ khi service truyền {@code applyDepositRulePreBooked} (xem {@code main.md} B; Walk-in không cọc — mục J).
     */
    public record BookingStayEstimate(
            BigDecimal subtotal,
            BigDecimal depositRecommended,
            long unitCount,
            String unitLabelVi,
            List<BookingStayEstimateLine> lines
    ) {
        public static BookingStayEstimate empty() {
            return new BookingStayEstimate(
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    0,
                    "đêm",
                    Collections.emptyList()
            );
        }
    }

    /**
     * Một dòng chi tiết trong {@link BookingStayEstimate}.
     */
    public record BookingStayEstimateLine(
            String roomDisplayName,
            String roomTypeName,
            long units,
            String unitLabelVi,
            BigDecimal unitPrice,
            BigDecimal lineTotal
    ) {
    }

    /**
     * Gán khách vào phiếu ({@code GuestDetail}): một {@code guestId} và cờ đại diện (LEADER / MEMBER theo {@code final.sql}).
     */
    public record ReservationGuestRoleAssignment(String guestId, boolean leader) {
    }

    /** Dòng tra cứu phiếu đặt phòng (Reservation). */
    public record DocumentReservationLookupRow(
            String reservationId,
            LocalDateTime bookingDate,
            String bookingType,
            String statusReservation,
            LocalDateTime expectedCheckIn,
            LocalDateTime expectedCheckOut,
            Integer adultCount,
            String staffId
    ) {
    }
}
