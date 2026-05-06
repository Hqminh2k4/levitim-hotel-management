package com.levitim.dao.interfaces;

import com.levitim.entities.Reservation;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Persistence for {@code Reservation} (final.sql).
 */
public interface IReservationDAO {

    Optional<Reservation> findById(String reservationId) throws SQLException;

    /**
     * @return number of rows updated (0 if id missing)
     */
    int updateStatusReservation(String reservationId, String statusReservation) throws SQLException;

    void insertReservation(Reservation reservation) throws SQLException;

    int updateExpectedCheckOut(String reservationId, LocalDateTime expectedCheckOut) throws SQLException;
}
