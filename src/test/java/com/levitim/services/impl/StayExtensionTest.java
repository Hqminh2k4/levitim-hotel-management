package com.levitim.services.impl;

import com.levitim.dao.interfaces.*;
import com.levitim.entities.Reservation;
import com.levitim.entities.ReservationDetail;
import com.levitim.entities.Room;
import com.levitim.services.ServiceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** extendWalkInStay với DAO giả, không kết nối database. */
class StayExtensionTest {

    private static final String DET = "RD1";
    private static final String RES = "RSV1";
    private static final String ROOM = "101";
    private static final String TYPE = "STD";
    private static final LocalDate DAY = LocalDate.of(2027, 1, 1);
    private static final LocalDateTime CHECK_IN = DAY.atTime(1, 0);
    private static final LocalDateTime OLD_OUT = DAY.atTime(3, 0);
    private static final BigDecimal HOURLY_PAID = new BigDecimal("200000");
    private static final BigDecimal NIGHTLY = new BigDecimal("500000");

    private IReservationDAO reservationDAO;
    private IReservationDetailDAO reservationDetailDAO;
    private IRoomDAO roomDAO;
    private IStayExtensionDAO stayExtensionDAO;
    private BookingService service;

    @BeforeEach
    void setUp() throws Exception {
        reservationDAO = mock(IReservationDAO.class);
        reservationDetailDAO = mock(IReservationDetailDAO.class);
        roomDAO = mock(IRoomDAO.class);
        stayExtensionDAO = mock(IStayExtensionDAO.class);
        IRoomRateDAO roomRateDAO = mock(IRoomRateDAO.class);

        Reservation r = new Reservation();
        r.setReservationId(RES);
        r.setBookingType("WalkIn");
        r.setStatusReservation("CheckedIn");
        r.setExpectedCheckIn(CHECK_IN);
        r.setExpectedCheckOut(OLD_OUT);

        ReservationDetail d = new ReservationDetail();
        d.setDetailId(DET);
        d.setReservationId(RES);
        d.setRoomId(ROOM);
        d.setStatusRD("CheckedIn");
        d.setRentalType(true);
        d.setActualRentalPrice(HOURLY_PAID);

        when(reservationDAO.findById(RES)).thenReturn(Optional.of(r));
        when(reservationDetailDAO.findByDetailId(DET)).thenReturn(Optional.of(d));
        when(roomDAO.findByRoomId(ROOM)).thenReturn(Optional.of(new Room(ROOM, "Phòng 101", TYPE, "Occupied", true)));
        when(roomRateDAO.findCurrentPriceMap()).thenReturn(Map.of(TYPE, Map.of(0, NIGHTLY, 1, new BigDecimal("100000"))));

        // Các DAO không dùng trong luồng gia hạn: mock trống, mặc định trả Optional.empty()/0.
        service = new BookingService(
                mock(IDepositReceiptDAO.class), mock(IDepositReceiptDraftDAO.class), mock(IRoomTypeDAO.class),
                roomDAO, roomRateDAO, reservationDAO, reservationDetailDAO,
                mock(ISurchargePolicyDAO.class), mock(ISurchargeRecordDAO.class), mock(IRoomChangeRecordDAO.class),
                mock(IShiftRecordDAO.class), mock(IInvoiceDAO.class), mock(IInvoiceDetailDAO.class),
                mock(IGuestDetailDAO.class), mock(IExtraServiceDAO.class), mock(IServiceUsageDAO.class),
                mock(IPromotionDAO.class), mock(IRefundReceiptDAO.class), mock(IRoomAssetDAO.class),
                stayExtensionDAO);
    }

    private void prebookAt(LocalDateTime checkIn) throws Exception {
        when(reservationDetailDAO.findFirstPendingPreBookedCheckInForRoomOnDate(ROOM, checkIn.toLocalDate()))
                .thenReturn(Optional.of(checkIn));
    }

    @Test
    void a_rejectsWhenNightConversionHitsSameDayPrebook() throws Exception {
        prebookAt(DAY.atTime(14, 0));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.extendWalkInStay(DET, "NV1", DAY.atTime(10, 0), null));
        assertTrue(ex.getMessage().contains("vượt 8 tiếng"), ex.getMessage());
        assertTrue(ex.getMessage().contains("12:00 ngày 02/01/2027"), ex.getMessage());
        assertTrue(ex.getMessage().contains("đã có khách đặt trước"), ex.getMessage());

        verifyNoInteractions(stayExtensionDAO);
        verify(reservationDAO, never()).updateExpectedCheckOut(anyString(), any());
        verify(reservationDetailDAO, never()).updateRoomAndPrice(anyString(), any(), any(), any());
        verify(roomDAO, never()).updateStatusRoom(anyString(), anyString());
    }

    @Test
    void b_allowsWhenPrebookIsNextDayAt14() throws Exception {
        prebookAt(DAY.plusDays(1).atTime(14, 0));

        service.extendWalkInStay(DET, "NV1", DAY.atTime(10, 0), null);

        LocalDateTime noonNextDay = DAY.plusDays(1).atTime(12, 0);
        verify(reservationDAO).updateExpectedCheckOut(RES, noonNextDay);
        verify(stayExtensionDAO).insert(anyString(), eq(DET), eq(OLD_OUT), eq(noonNextDay),
                any(), any(), any(), eq("NV1"), any());
    }

    @Test
    void c_convertsToNightRateWhenNoPrebook() throws Exception {
        service.extendWalkInStay(DET, "NV1", DAY.atTime(10, 0), null);

        verify(reservationDAO).updateExpectedCheckOut(RES, DAY.plusDays(1).atTime(12, 0));
        verify(reservationDetailDAO).updateRoomAndPrice(DET, ROOM, new BigDecimal("500000.00"), false);
    }

    @Test
    void d_exactlyEightHoursStaysHourly() throws Exception {
        LocalDateTime requested = CHECK_IN.plusHours(8);

        service.extendWalkInStay(DET, "NV1", requested, null);

        verify(reservationDAO).updateExpectedCheckOut(RES, requested);
        verify(reservationDetailDAO).updateRoomAndPrice(DET, ROOM, HOURLY_PAID, true);
    }
}
