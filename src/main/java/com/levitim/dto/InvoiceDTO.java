package com.levitim.dto;

import com.levitim.entities.Invoice;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

public final class InvoiceDTO {
    /** Một dòng check-in dự kiến / thực tế trong ngày (Reservation + Detail + Guest). */
    public record DashboardCheckInRow(String guestName, String typeAndRoom, String timeHm) {
    }

    /**
     * Tổng hợp từ Room + Booking + Invoice + Guest + ReservationDetail + InvoiceDetail (không DAO thống kê tổng hợp ngoài bảng).
     */
    public record DashboardSnapshot(
            int totalRooms,
            int vacantRooms,
            int reservedRooms,
            int occupiedRooms,
            int dirtyRooms,
            int cleaningRooms,
            int maintenanceRooms,
            int pendingReservationDetailRows,
            long totalInvoicesIssued,
            List<InvoiceSummaryDto> recentInvoices,
            long totalGuests,
            BigDecimal revenueCurrentMonth,
            BigDecimal revenuePreviousMonth,
            double occupancyPercent,
            List<InvoiceMonthTotal> monthlyNetCurrentYear,
            BigDecimal serviceChargeCurrentMonth,
            BigDecimal serviceChargePreviousMonth,
            long activeReservationDetailCount,
            long reservationDetailsBookedThisMonth,
            long reservationDetailsBookedPreviousMonth,
            /** Dòng chi tiết đặt phòng (bookingDate) trong năm của biểu đồ, trạng thái còn hiệu lực. */
            long reservationDetailsBookedInChartYear,
            long reservationDetailsBookedInChartPrevYear,
            List<RoomTypeShare> roomTypeMix,
            int checkInsTodayCount,
            List<DashboardCheckInRow> checkInsToday,
            List<DashboardTopServiceRow> topServiceLines,
            /** Tổng netPayableAmount trong năm của chuỗi biểu đồ (theo issueDate). */
            BigDecimal revenueYearTotal,
            BigDecimal revenuePrevYearTotal,
            BigDecimal serviceChargeYearTotal,
            BigDecimal serviceChargePrevYearTotal
    ) {
    }

    /** Gộp dòng ServiceCharge trên HĐ (theo mô tả): đơn giá TB có trọng số theo số lượng, doanh thu = tổng tiền dòng. */
    public record DashboardTopServiceRow(String descriptionText, BigDecimal unitPrice, BigDecimal totalAmount) {
    }

    /** Tỷ lệ phòng theo loại (phòng đang KD). */
    public record RoomTypeShare(String typeName, int roomCount, double percentOfActiveRooms) {
    }

    public record CheckoutInvoiceChargeLine(
            String type,
            String referenceId,
            String description,
            BigDecimal quantity,
            String unit,
            BigDecimal unitPrice,
            BigDecimal amount,
            LocalDateTime startTime,
            LocalDateTime endTime,
            String note) {
    }

    public record CheckoutInvoiceDraft(
            String invoiceId,
            String reservationId,
            String bookingType,
            String statusReservation,
            String staffId,
            String staffName,
            String representativeGuestName,
            String representativeGuestPhone,
            LocalDateTime issueTime,
            LocalDateTime expectedCheckIn,
            LocalDateTime expectedCheckOut,
            String promoCode,
            List<CheckoutInvoiceRoomLine> rooms,
            List<CheckoutInvoiceRoomBreakdown> roomBreakdowns,
            CheckoutInvoiceTotals totals) {
    }

    public record CheckoutInvoiceRoomBreakdown(
            String reservationDetailId,
            String roomId,
            String roomName,
            List<CheckoutInvoiceChargeLine> roomCharges,
            List<CheckoutInvoiceChargeLine> serviceCharges,
            List<CheckoutInvoiceChargeLine> depositReceipts,
            List<CheckoutInvoiceChargeLine> surchargeCharges,
            List<CheckoutInvoiceChargeLine> adjustmentCharges) {
    }

    public record CheckoutInvoiceRoomLine(
            String reservationDetailId,
            String roomId,
            String roomName,
            String roomType,
            BigDecimal unitPrice,
            BigDecimal quantity,
            String unit,
            String durationText,
            BigDecimal amount) {
    }

    public record CheckoutInvoiceTotals(
            BigDecimal totalRoom,
            BigDecimal totalService,
            BigDecimal totalSurcharge,
            BigDecimal totalDiscount,
            BigDecimal totalDeposit,
            BigDecimal totalRefunded,
            BigDecimal grossAmount,
            BigDecimal netPayable) {
    }

    public record CheckoutPaymentRequest(
            String reservationId,
            String staffId,
            boolean bankTransfer,
            BigDecimal cashReceived,
            String transferNote) {
    }

    /** Tổng netPayable theo tháng (một năm) — truy vấn từ bảng Invoice. */
    public record InvoiceMonthTotal(int month1To12, BigDecimal totalNet) {
    }

    /**
     * Dòng tóm tắt hóa đơn cho bảng UI (không thay thế entity {@link Invoice} khi ghi DB).
     */
    public record InvoiceSummaryDto(
            String invoiceId,
            String reservationId,
            LocalDateTime issueDate,
            LocalDateTime paymentDate,
            BigDecimal netPayableAmount,
            boolean bankTransfer
    ) {
        public static InvoiceSummaryDto fromEntity(Invoice inv) {
            return new InvoiceSummaryDto(
                    inv.getInvoiceId(),
                    inv.getReservationId(),
                    inv.getIssueDate(),
                    inv.getPaymentDate(),
                    Objects.requireNonNullElse(inv.getNetPayableAmount(), BigDecimal.ZERO),
                    Boolean.TRUE.equals(inv.getPaymentMethod())
            );
        }
    }

    public record DateAmountRow(LocalDate day, BigDecimal amount) {
    }

    /** Một dòng tổng hợp (nhãn + số tiền) từ bảng gốc qua truy vấn hợp lệ. */
    public record NamedAmountRow(String label, BigDecimal amount) {
    }
}
