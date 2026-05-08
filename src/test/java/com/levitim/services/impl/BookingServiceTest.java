package com.levitim.services.impl;

import com.levitim.dao.interfaces.IDepositReceiptDAO;
import com.levitim.dao.interfaces.IReservationDAO;
import com.levitim.dao.interfaces.IReservationDetailDAO;
import com.levitim.dao.interfaces.IRoomDAO;
import com.levitim.dao.interfaces.IRoomRateDAO;
import com.levitim.dao.interfaces.IRoomTypeDAO;
import com.levitim.dto.booking.BookingStayEstimate;
import com.levitim.dto.booking.DepositReceiptSlice;
import com.levitim.dto.booking.PendingDepositRowDto;
import com.levitim.dto.dashboard.DashboardCheckInRow;
import com.levitim.entities.Reservation;
import com.levitim.entities.ReservationDetail;
import com.levitim.entities.Room;
import com.levitim.entities.RoomRate;
import com.levitim.services.ServiceException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookingServiceTest {

    @Test
    void collectDeposit_rejectsBlankStaffId() {
        BookingService svc = new BookingService(
                new StubDepositReceiptDAO(),
                new StubRoomTypeDAO(),
                new StubRoomDAO(),
                new StubRoomRateDAO()
        );
        assertThrows(ServiceException.class, () ->
                svc.collectDeposit("  ", "RD001", BigDecimal.ONE, false, null));
    }

    @Test
    void isReservationReadyForPayment_delegatesToDao() throws SQLException {
        var depositDao = new StubDepositReceiptDAO();
        depositDao.ready = true;
        BookingService svc = new BookingService(
                depositDao,
                new StubRoomTypeDAO(),
                new StubRoomDAO(),
                new StubRoomRateDAO()
        );
        assertTrue(svc.isReservationReadyForPayment("RSV01"));
        depositDao.ready = false;
        assertFalse(svc.isReservationReadyForPayment("RSV01"));
    }

    @Test
    void getActiveRoomIdsOrdered_sortsByTrailingNumber() throws SQLException {
        var roomDao = new StubRoomDAO();
        roomDao.ids = List.of("RM010", "RM002", "RM020");
        BookingService svc = new BookingService(
                new StubDepositReceiptDAO(),
                new StubRoomTypeDAO(),
                roomDao,
                new StubRoomRateDAO()
        );
        assertEquals(List.of("RM002", "RM010", "RM020"), svc.getActiveRoomIdsOrdered());
    }

    @Test
    void getRoomTypeSummaries_buildsFromDaos() throws SQLException {
        var typeDao = new StubRoomTypeDAO();
        typeDao.types = List.of(new IRoomTypeDAO.RoomTypeRow("T1", "Deluxe", 2, true));
        var roomDao = new StubRoomDAO();
        roomDao.counts = Map.of("T1", new IRoomDAO.RoomCountRow("T1", 5, 3));
        var rateDao = new StubRoomRateDAO();
        rateDao.priceMap = Map.of("T1", Map.of(0, new BigDecimal("500000"), 1, new BigDecimal("80000")));

        BookingService svc = new BookingService(
                new StubDepositReceiptDAO(),
                typeDao,
                roomDao,
                rateDao
        );
        var summaries = svc.getRoomTypeSummaries();
        assertEquals(1, summaries.size());
        assertEquals("T1", summaries.get(0).getRoomTypeId());
        assertEquals(3, summaries.get(0).getVacantCount());
        assertEquals(5, summaries.get(0).getTotalRooms());
    }

    @Test
    void estimateStayForRooms_preBookedNightly_depositHalf() throws SQLException {
        Room r = new Room();
        r.setRoomId("R01");
        r.setRoomTypeId("T1");
        var roomDao = new StubRoomDAO();
        roomDao.optionalRoom = Optional.of(r);

        var typeDao = new StubRoomTypeDAO();
        typeDao.types = List.of(new IRoomTypeDAO.RoomTypeRow("T1", "Deluxe", 2, true));
        roomDao.counts = Map.of("T1", new IRoomDAO.RoomCountRow("T1", 5, 3));
        var rateDao = new StubRoomRateDAO();
        rateDao.priceMap = Map.of("T1", Map.of(0, new BigDecimal("400000"), 1, new BigDecimal("50000")));

        BookingService svc = new BookingService(
                new StubDepositReceiptDAO(),
                typeDao,
                roomDao,
                rateDao
        );
        LocalDateTime in = LocalDateTime.of(2026, 5, 4, 14, 0);
        LocalDateTime out = LocalDateTime.of(2026, 5, 5, 12, 0);
        BookingStayEstimate est = svc.estimateStayForRooms(
                List.of("R01"),
                in,
                out,
                false,
                true,
                1);
        assertEquals(1, est.unitCount());
        assertEquals(0, new BigDecimal("200000").compareTo(est.depositRecommended()));
        assertEquals(0, new BigDecimal("400000").compareTo(est.subtotal()));
    }

    @Test
    void estimateStayForRooms_walkInHourly_minTwoHoursNoDeposit() throws SQLException {
        Room r = new Room();
        r.setRoomId("R01");
        r.setRoomTypeId("T1");
        var roomDao = new StubRoomDAO();
        roomDao.optionalRoom = Optional.of(r);

        var typeDao = new StubRoomTypeDAO();
        typeDao.types = List.of(new IRoomTypeDAO.RoomTypeRow("T1", "Deluxe", 2, true));
        roomDao.counts = Map.of("T1", new IRoomDAO.RoomCountRow("T1", 5, 3));
        var rateDao = new StubRoomRateDAO();
        rateDao.priceMap = Map.of("T1", Map.of(0, new BigDecimal("400000"), 1, new BigDecimal("50000")));

        BookingService svc = new BookingService(
                new StubDepositReceiptDAO(),
                typeDao,
                roomDao,
                rateDao
        );
        LocalDateTime in = LocalDateTime.of(2026, 5, 4, 14, 0);
        LocalDateTime out = LocalDateTime.of(2026, 5, 4, 15, 30);
        BookingStayEstimate est = svc.estimateStayForRooms(
                List.of("R01"),
                in,
                out,
                true,
                false,
                2);
        assertEquals(2, est.unitCount());
        assertEquals(0, BigDecimal.ZERO.compareTo(est.depositRecommended()));
        assertEquals(0, new BigDecimal("100000").compareTo(est.subtotal()));
    }

    @Test
    void collectDeposit_happyPath_callsInsert() {
        var depositDao = new StubDepositReceiptDAO();
        BookingService svc = new BookingService(
                depositDao,
                new StubRoomTypeDAO(),
                new StubRoomDAO(),
                new StubRoomRateDAO()
        );
        assertDoesNotThrow(() ->
                svc.collectDeposit("NV01", "DET01", new BigDecimal("100000"), false, "ok"));
        assertTrue(depositDao.insertCalled);
    }

    @Test
    void filterRowsByReservationId_blankReturnsAll() {
        BookingService svc = new BookingService();
        var a = row("d1", "R1");
        var b = row("d2", "R2");
        List<PendingDepositRowDto> all = List.of(a, b);
        assertEquals(2, svc.filterRowsByReservationId(all, "").size());
        assertEquals(2, svc.filterRowsByReservationId(all, "   ").size());
    }

    @Test
    void filterRowsByReservationId_trimsAndMatchesExactCodeOrPhone() {
        BookingService svc = new BookingService();
        var a = row("d1", "RSV-01", "0907000001");
        var b = row("d2", "RSV-02", "0907000002");
        List<PendingDepositRowDto> all = List.of(a, b);
        assertEquals(1, svc.filterRowsByReservationId(all, " RSV-01 ").size());
        assertEquals("d1", svc.filterRowsByReservationId(all, "RSV-01").get(0).getReservationDetailId());
        assertEquals(0, svc.filterRowsByReservationId(all, "rsv-0").size());
        assertEquals(1, svc.filterRowsByReservationId(all, "000002").size());
    }

    @Test
    void createReservationMultiRoom_usesProvidedReservationId() throws SQLException {
        Room room = new Room();
        room.setRoomId("RM101");
        room.setRoomTypeId("T1");
        room.setStatusRoom("Vacant");
        var roomDao = new StubRoomDAO();
        roomDao.optionalRoom = Optional.of(room);
        var rateDao = new StubRoomRateDAO();
        rateDao.priceMap = Map.of("T1", Map.of(0, new BigDecimal("500000")));
        var resDao = new StubReservationDAO();
        var detDao = new StubReservationDetailDAO();
        BookingService svc = new BookingService(
                new StubDepositReceiptDAO(),
                new StubRoomTypeDAO(),
                roomDao,
                rateDao,
                resDao,
                detDao
        );

        String rid = svc.createReservationMultiRoom(
                "RSV-DRAFT-01",
                "NV01",
                "PreBooked",
                List.of("RM101"),
                LocalDateTime.of(2026, 5, 7, 14, 0),
                LocalDateTime.of(2026, 5, 8, 12, 0),
                null,
                2);

        assertEquals("RSV-DRAFT-01", rid);
        assertEquals("RSV-DRAFT-01", resDao.insertedReservation.getReservationId());
        assertEquals("RSV-DRAFT-01", detDao.insertedDetail.getReservationId());
    }

    @Test
    void checkInPreBookedDetail_updatesWhenPending() throws SQLException {
        var resDao = new StubReservationDAO();
        resDao.reservation = res("RS1", "PreBooked", "Pending");
        var detDao = new StubReservationDetailDAO();
        detDao.detail = det("D1", "RS1", "Pending");
        BookingService svc = bookingWithReservationStubs(resDao, detDao);
        assertDoesNotThrow(() -> svc.checkInPreBookedDetail("D1", "NV01"));
        assertEquals(1, detDao.updateCheckInCount);
        assertEquals(BookingService.STATUS_RD_AFTER_CHECK_IN, detDao.lastCheckInStatusRd);
    }

    @Test
    void checkInPreBookedDetail_rejectsWalkIn() throws SQLException {
        var resDao = new StubReservationDAO();
        resDao.reservation = res("RS1", "WalkIn", "Pending");
        var detDao = new StubReservationDetailDAO();
        detDao.detail = det("D1", "RS1", "Pending");
        BookingService svc = bookingWithReservationStubs(resDao, detDao);
        assertThrows(ServiceException.class, () -> svc.checkInPreBookedDetail("D1", "NV01"));
        assertEquals(0, detDao.updateCheckInCount);
    }

    @Test
    void checkInPreBookedDetail_rejectsWhenNotPending() throws SQLException {
        var resDao = new StubReservationDAO();
        resDao.reservation = res("RS1", "PreBooked", "Pending");
        var detDao = new StubReservationDetailDAO();
        detDao.detail = det("D1", "RS1", "InHouse");
        BookingService svc = bookingWithReservationStubs(resDao, detDao);
        assertThrows(ServiceException.class, () -> svc.checkInPreBookedDetail("D1", "NV01"));
        assertEquals(0, detDao.updateCheckInCount);
    }

    private static BookingService bookingWithReservationStubs(StubReservationDAO resDao,
                                                              StubReservationDetailDAO detDao) {
        return new BookingService(
                new StubDepositReceiptDAO(),
                new StubRoomTypeDAO(),
                new StubRoomDAO(),
                new StubRoomRateDAO(),
                resDao,
                detDao
        );
    }

    private static Reservation res(String id, String bookingType, String statusReservation) {
        Reservation r = new Reservation();
        r.setReservationId(id);
        r.setBookingType(bookingType);
        r.setStatusReservation(statusReservation);
        return r;
    }

    private static ReservationDetail det(String detailId, String reservationId, String statusRd) {
        ReservationDetail d = new ReservationDetail();
        d.setDetailId(detailId);
        d.setReservationId(reservationId);
        d.setStatusRD(statusRd);
        d.setRoomId("R01");
        d.setActualRentalPrice(BigDecimal.ONE);
        return d;
    }

    private static PendingDepositRowDto row(String detailId, String reservationId) {
        return row(detailId, reservationId, null);
    }

    private static PendingDepositRowDto row(String detailId, String reservationId, String phone) {
        return new PendingDepositRowDto(
                detailId,
                reservationId,
                "RM1",
                "PreBooked",
                "Pending",
                BigDecimal.ONE,
                false,
                BigDecimal.ZERO,
                LocalDateTime.now(),
                LocalDateTime.now(),
                LocalDateTime.now().plusDays(1),
                null,
                null,
                phone
        );
    }

    private static final class StubDepositReceiptDAO implements IDepositReceiptDAO {
        boolean ready;
        boolean insertCalled;
        /** Mặc định > 0 để luồng nhận phòng PreBooked (kiểm tra cọc) không fail trong test. */
        BigDecimal sumDepositForReservation = BigDecimal.valueOf(500_000);

        @Override
        public List<PendingDepositRowDto> findPendingDepositRows() throws SQLException {
            return Collections.emptyList();
        }

        @Override
        public boolean isReservationReadyForPayment(String reservationId) throws SQLException {
            return ready;
        }

        @Override
        public void insertDepositReceipt(String receiptId,
                                         String staffId,
                                         String reservationDetailId,
                                         BigDecimal depositAmount,
                                         boolean bankTransfer,
                                         String remarks,
                                         LocalDateTime paymentTime) throws SQLException {
            insertCalled = true;
        }

        @Override
        public BigDecimal sumDepositAmountForReservation(String reservationId) throws SQLException {
            return sumDepositForReservation != null ? sumDepositForReservation : BigDecimal.ZERO;
        }

        @Override
        public BigDecimal sumDepositAmountForDetail(String reservationDetailId) throws SQLException {
            return BigDecimal.ZERO;
        }

        @Override
        public List<DepositReceiptSlice> listDepositReceiptsForDetail(String reservationDetailId) throws SQLException {
            return Collections.emptyList();
        }
    }

    private static final class StubRoomTypeDAO implements IRoomTypeDAO {
        List<IRoomTypeDAO.RoomTypeRow> types = Collections.emptyList();

        @Override
        public List<IRoomTypeDAO.RoomTypeRow> findAllActive() throws SQLException {
            return types;
        }

        @Override
        public List<RoomTypeRow> findAllOrdered() throws SQLException {
            return types;
        }

        @Override
        public int updateRoomType(String roomTypeId, String typeName, int maxOccupancy, boolean isActive) throws SQLException {
            return 0;
        }
    }

    private static final class StubRoomDAO implements IRoomDAO {
        List<String> ids = Collections.emptyList();
        Map<String, IRoomDAO.RoomCountRow> counts = Collections.emptyMap();
        Optional<Room> optionalRoom = Optional.empty();

        @Override
        public List<String> findActiveRoomIds() throws SQLException {
            return ids;
        }

        @Override
        public Map<String, IRoomDAO.RoomCountRow> countByRoomType() throws SQLException {
            return counts;
        }

        @Override
        public Optional<Room> findByRoomId(String roomId) throws SQLException {
            return optionalRoom;
        }

        @Override
        public int updateStatusRoom(String roomId, String statusRoom) throws SQLException {
            return 0;
        }

        @Override
        public Map<String, String> findStatusRoomByRoomIds(List<String> roomIds) throws SQLException {
            return Map.of();
        }

        @Override
        public List<Room> findRoomsOrdered(boolean onlyActive) throws SQLException {
            return Collections.emptyList();
        }

        @Override
        public int insertRoom(String roomId, String roomName, String roomTypeId, String statusRoom, boolean isActive) throws SQLException {
            return 0;
        }

        @Override
        public int updateRoom(String roomId, String roomName, String roomTypeId, String statusRoom, boolean isActive) throws SQLException {
            return 0;
        }

        @Override
        public int updateRoomActive(String roomId, boolean isActive) throws SQLException {
            return 0;
        }
    }

    private static final class StubRoomRateDAO implements IRoomRateDAO {
        Map<String, Map<Integer, BigDecimal>> priceMap = Collections.emptyMap();

        @Override
        public List<RoomRate> findAllOrdered() throws SQLException {
            return Collections.emptyList();
        }

        @Override
        public List<IRoomRateDAO.RoomRateRow> findCurrentlyEffectiveRows() throws SQLException {
            return Collections.emptyList();
        }

        @Override
        public Map<String, Map<Integer, BigDecimal>> findCurrentPriceMap() throws SQLException {
            return priceMap;
        }

        @Override
        public void insert(RoomRate rate) throws SQLException {
        }

        @Override
        public int update(RoomRate rate) throws SQLException {
            return 0;
        }
    }

    private static final class StubReservationDAO implements IReservationDAO {
        Reservation reservation;
        Reservation insertedReservation;

        @Override
        public Optional<Reservation> findById(String reservationId) throws SQLException {
            if (reservation != null && reservation.getReservationId().equals(reservationId)) {
                return Optional.of(reservation);
            }
            return Optional.empty();
        }

        @Override
        public int updateStatusReservation(String reservationId, String statusReservation) throws SQLException {
            return 0;
        }

        @Override
        public void insertReservation(Reservation reservation) throws SQLException {
            insertedReservation = reservation;
        }

        @Override
        public int updateExpectedCheckOut(String reservationId, LocalDateTime expectedCheckOut) throws SQLException {
            return 0;
        }
    }

    private static final class StubReservationDetailDAO implements IReservationDetailDAO {
        ReservationDetail detail;
        ReservationDetail insertedDetail;
        int updateCheckInCount;
        String lastCheckInStatusRd;

        @Override
        public Optional<ReservationDetail> findByDetailId(String detailId) throws SQLException {
            if (detail != null && detail.getDetailId().equals(detailId)) {
                return Optional.of(detail);
            }
            return Optional.empty();
        }

        @Override
        public List<ReservationDetail> findByReservationId(String reservationId) throws SQLException {
            return Collections.emptyList();
        }

        @Override
        public int updateStatusRD(String detailId, String statusRD) throws SQLException {
            return 0;
        }

        @Override
        public int updateCheckIn(String detailId, LocalDateTime actualCheckInTime, String statusRD) throws SQLException {
            updateCheckInCount++;
            lastCheckInStatusRd = statusRD;
            return 1;
        }

        @Override
        public int updateCheckOut(String detailId, LocalDateTime actualCheckOutTime, String statusRD) throws SQLException {
            return 0;
        }

        @Override
        public int updateRoomAndPrice(String detailId, String newRoomId, BigDecimal newActualRentalPrice, Boolean rentalType) throws SQLException {
            return 0;
        }

        @Override
        public void insertDetail(ReservationDetail detail) throws SQLException {
            insertedDetail = detail;
        }

        @Override
        public long countActiveReservationDetails() throws SQLException {
            return 0L;
        }

        @Override
        public long countActiveReservationDetailsBookedInMonth(int year, int month) throws SQLException {
            return 0L;
        }

        @Override
        public long countActiveReservationDetailsBookedInYear(int year) throws SQLException {
            return 0L;
        }

        @Override
        public int countCheckInsOnDate(LocalDate date) throws SQLException {
            return 0;
        }

        @Override
        public List<DashboardCheckInRow> findCheckInsOnDate(LocalDate date, int limit) throws SQLException {
            return Collections.emptyList();
        }
    }
}
