package com.levitim.services.impl;

import com.levitim.dao.impl.GuestDAO;
import com.levitim.dao.impl.InvoiceDAO;
import com.levitim.dao.impl.InvoiceDetailDAO;
import com.levitim.dao.impl.ReservationDetailDAO;
import com.levitim.dao.impl.RoomDAO;
import com.levitim.dao.impl.RoomTypeDAO;
import com.levitim.dao.interfaces.IGuestDAO;
import com.levitim.dao.interfaces.IInvoiceDAO;
import com.levitim.dao.interfaces.IInvoiceDetailDAO;
import com.levitim.dao.interfaces.IReservationDetailDAO;
import com.levitim.dao.interfaces.IRoomDAO;
import com.levitim.dao.interfaces.IRoomTypeDAO;
import com.levitim.dto.dashboard.DashboardCheckInRow;
import com.levitim.dto.dashboard.DashboardSnapshot;
import com.levitim.dto.dashboard.DashboardTopServiceRow;
import com.levitim.dto.dashboard.RoomTypeShare;
import com.levitim.dto.invoice.InvoiceMonthTotal;
import com.levitim.dto.invoice.InvoiceSummaryDto;
import com.levitim.entities.Invoice;
import com.levitim.entities.Room;
import com.levitim.services.ServiceException;
import com.levitim.services.interfaces.IBookingService;
import com.levitim.services.interfaces.IDashboardService;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;

/**
 * Tổng quan: Room + Booking + Invoice + Guest + ReservationDetail + InvoiceDetail (không DAO thống kê tổng hợp ngoài bảng).
 */
public class DashboardService implements IDashboardService {

    private final IRoomDAO roomDAO;
    private final IBookingService bookingService;
    private final IInvoiceDAO invoiceDAO;
    private final IGuestDAO guestDAO;
    private final IReservationDetailDAO reservationDetailDAO;
    private final IInvoiceDetailDAO invoiceDetailDAO;
    private final IRoomTypeDAO roomTypeDAO;

    public DashboardService() {
        this(
                new RoomDAO(),
                new BookingService(),
                new InvoiceDAO(),
                new GuestDAO(),
                new ReservationDetailDAO(),
                new InvoiceDetailDAO(),
                new RoomTypeDAO()
        );
    }

    public DashboardService(IRoomDAO roomDAO,
                            IBookingService bookingService,
                            IInvoiceDAO invoiceDAO,
                            IGuestDAO guestDAO,
                            IReservationDetailDAO reservationDetailDAO,
                            IInvoiceDetailDAO invoiceDetailDAO,
                            IRoomTypeDAO roomTypeDAO) {
        this.roomDAO = roomDAO;
        this.bookingService = bookingService;
        this.invoiceDAO = invoiceDAO;
        this.guestDAO = guestDAO;
        this.reservationDetailDAO = reservationDetailDAO;
        this.invoiceDetailDAO = invoiceDetailDAO;
        this.roomTypeDAO = roomTypeDAO;
    }

    @Override
    public DashboardSnapshot loadSnapshot() throws ServiceException {
        return loadSnapshot(LocalDate.now().getYear());
    }

    @Override
    public DashboardSnapshot loadSnapshot(int monthlySeriesYear) throws ServiceException {
        List<Room> rooms;
        try {
            rooms = roomDAO.findRoomsOrdered(true);
        } catch (SQLException e) {
            throw new ServiceException("Không tải được danh sách phòng: " + e.getMessage());
        }
        int vacantN = 0;
        int reservedN = 0;
        int occupiedCount = 0;
        int dirtyN = 0;
        int cleaningN = 0;
        int maintenanceN = 0;
        for (Room r : rooms) {
            String st = r.getStatusRoom() != null ? r.getStatusRoom() : "";
            switch (st) {
                case "Vacant" -> vacantN++;
                case "Reserved" -> reservedN++;
                case "Occupied" -> occupiedCount++;
                case "Dirty" -> dirtyN++;
                case "Cleaning" -> cleaningN++;
                case "Maintenance" -> maintenanceN++;
                default -> {
                }
            }
        }
        int totalRooms = Math.max(1, rooms.size());

        int pendingLines = bookingService.getPendingDepositRows().size();

        long invCount;
        List<Invoice> recent;
        long guestCount;
        BigDecimal revCur;
        BigDecimal revPrev;
        List<InvoiceMonthTotal> monthly;
        BigDecimal svcCur;
        BigDecimal svcPrev;
        long activeDetails;
        long bookedThisMonth;
        long bookedPrevMonth;
        long bookedChartYear = 0L;
        long bookedChartPrevYear = 0L;
        List<RoomTypeShare> roomMix;
        int checkInCount;
        List<DashboardCheckInRow> checkIns;
        List<DashboardTopServiceRow> topSvc;
        BigDecimal revYearTotal = BigDecimal.ZERO;
        BigDecimal revPrevYearTotal = BigDecimal.ZERO;
        BigDecimal svcYearTotal = BigDecimal.ZERO;
        BigDecimal svcPrevYearTotal = BigDecimal.ZERO;
        double occPct = 0.0;
        double occPrevYearPct = 0.0;
        try {
            invCount = invoiceDAO.countAll();
            recent = invoiceDAO.findRecent(8);
            guestCount = guestDAO.countAll();
            LocalDate today = LocalDate.now();
            int y = today.getYear();
            int m = today.getMonthValue();
            revCur = invoiceDAO.sumNetPayableForMonth(y, m);
            int pm = m - 1;
            int py = y;
            if (pm < 1) {
                pm = 12;
                py = y - 1;
            }
            revPrev = invoiceDAO.sumNetPayableForMonth(py, pm);
            monthly = invoiceDAO.sumNetPayableByMonth(monthlySeriesYear);
            svcCur = invoiceDAO.sumServiceChargeForMonth(y, m);
            svcPrev = invoiceDAO.sumServiceChargeForMonth(py, pm);
            revYearTotal = invoiceDAO.sumNetPayableForYear(monthlySeriesYear);
            revPrevYearTotal = invoiceDAO.sumNetPayableForYear(monthlySeriesYear - 1);
            svcYearTotal = invoiceDAO.sumServiceChargeForYear(monthlySeriesYear);
            svcPrevYearTotal = invoiceDAO.sumServiceChargeForYear(monthlySeriesYear - 1);
            activeDetails = reservationDetailDAO.countActiveReservationDetails();
            bookedThisMonth = reservationDetailDAO.countActiveReservationDetailsBookedInMonth(y, m);
            bookedPrevMonth = reservationDetailDAO.countActiveReservationDetailsBookedInMonth(py, pm);
            bookedChartYear = reservationDetailDAO.countActiveReservationDetailsBookedInYear(monthlySeriesYear);
            bookedChartPrevYear = reservationDetailDAO.countActiveReservationDetailsBookedInYear(monthlySeriesYear - 1);
            roomMix = invoiceDetailDAO.findPaidRoomTypeShareByIssueYear(monthlySeriesYear);
            checkInCount = reservationDetailDAO.countCheckInsOnDate(today);
            checkIns = reservationDetailDAO.findCheckInsOnDate(today, 12);
            topSvc = invoiceDetailDAO.findTopServiceChargeByDescription(-3, 5);
            occPct = occupancyPercentForYear(monthlySeriesYear, totalRooms);
            occPrevYearPct = occupancyPercentForYear(monthlySeriesYear - 1, totalRooms);
        } catch (SQLException e) {
            throw new ServiceException("Không tải được dữ liệu tổng quan: " + e.getMessage());
        }
        List<InvoiceSummaryDto> recentDto = new ArrayList<>(recent.size());
        for (Invoice inv : recent) {
            recentDto.add(InvoiceSummaryDto.fromEntity(inv));
        }
        return new DashboardSnapshot(
                rooms.size(),
                vacantN,
                reservedN,
                occupiedCount,
                dirtyN,
                cleaningN,
                maintenanceN,
                pendingLines,
                invCount,
                List.copyOf(recentDto),
                guestCount,
                revCur,
                revPrev,
                occPct,
                occPrevYearPct,
                List.copyOf(monthly),
                svcCur,
                svcPrev,
                activeDetails,
                bookedThisMonth,
                bookedPrevMonth,
                bookedChartYear,
                bookedChartPrevYear,
                List.copyOf(roomMix),
                checkInCount,
                List.copyOf(checkIns),
                List.copyOf(topSvc),
                revYearTotal,
                revPrevYearTotal,
                svcYearTotal,
                svcPrevYearTotal
        );
    }

    private double occupancyPercentForYear(int year, int activeRoomCount) throws SQLException {
        if (activeRoomCount <= 0) {
            return 0.0;
        }
        long occupiedRoomNights = reservationDetailDAO.sumOccupiedRoomNightsInYear(year);
        long availableRoomNights = (long) activeRoomCount * Year.of(year).length();
        if (availableRoomNights <= 0) {
            return 0.0;
        }
        return Math.min(100.0, occupiedRoomNights * 100.0 / availableRoomNights);
    }

}
