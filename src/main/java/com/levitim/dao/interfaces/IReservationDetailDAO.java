package com.levitim.dao.interfaces;

import com.levitim.dto.dashboard.DashboardCheckInRow;
import com.levitim.entities.ReservationDetail;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Persistence for {@code ReservationDetail} (final.sql).
 */
public interface IReservationDetailDAO {

    Optional<ReservationDetail> findByDetailId(String detailId) throws SQLException;

    List<ReservationDetail> findByReservationId(String reservationId) throws SQLException;

    /**
     * @return rows updated
     */
    int updateStatusRD(String detailId, String statusRD) throws SQLException;

    int updateCheckIn(String detailId, LocalDateTime actualCheckInTime, String statusRD) throws SQLException;

    int updateCheckOut(String detailId, LocalDateTime actualCheckOutTime, String statusRD) throws SQLException;

    /**
     * Snapshot room and price (e.g. room change). When {@code rentalType} is null, {@code rentalType} column is left unchanged.
     */
    int updateRoomAndPrice(String detailId,
                           String newRoomId,
                           BigDecimal newActualRentalPrice,
                           Boolean rentalType) throws SQLException;

    void insertDetail(ReservationDetail detail) throws SQLException;

    long countActiveReservationDetails() throws SQLException;

    long countActiveReservationDetailsBookedInMonth(int year, int month) throws SQLException;

    /** Số dòng chi tiết đặt phòng còn hiệu lực có {@code YEAR(Reservation.bookingDate) = year}. */
    long countActiveReservationDetailsBookedInYear(int year) throws SQLException;

    long sumOccupiedRoomNightsInYear(int year) throws SQLException;

    int countCheckInsOnDate(LocalDate date) throws SQLException;

    List<DashboardCheckInRow> findCheckInsOnDate(LocalDate date, int limit) throws SQLException;

    Optional<java.time.LocalDateTime> findFirstPendingPreBookedCheckInForRoomOnDate(String roomId, LocalDate date) throws SQLException;
}
