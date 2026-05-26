package com.levitim.dao.interfaces;

import com.levitim.entities.GuestDetail;
import com.levitim.entities.Guest;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface IGuestDetailDAO {

    void insertGuestDetail(GuestDetail detail) throws SQLException;

    boolean existsGuestIdentityInReservation(String reservationId, String identityCard) throws SQLException;

    boolean existsGuestDetailForReservationAndGuest(String reservationId, String guestId) throws SQLException;

    boolean existsActiveStayForGuest(String guestId, String excludedDetailId) throws SQLException;

    int countGuestsForDetail(String detailId) throws SQLException;

    List<Guest> findGuestsForDetail(String detailId) throws SQLException;

    List<Guest> findGuestsForReservation(String reservationId) throws SQLException;

    Optional<Guest> findRepresentativeForReservation(String reservationId) throws SQLException;

    int assignDetailForGuestIdentity(String reservationId, String identityCard, String detailId) throws SQLException;

    int assignDetailForGuestId(String reservationId, String guestId, String detailId) throws SQLException;
}
