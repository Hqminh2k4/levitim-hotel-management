package com.levitim.dto.dashboard;

import com.levitim.dto.invoice.InvoiceMonthTotal;
import com.levitim.dto.invoice.InvoiceSummaryDto;

import java.math.BigDecimal;
import java.util.List;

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
        double occupancyPrevYearPercent,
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
