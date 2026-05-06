package com.levitim.dao.interfaces;

import com.levitim.entities.GuestDetail;

import java.sql.SQLException;

public interface IGuestDetailDAO {

    void insertGuestDetail(GuestDetail detail) throws SQLException;

    boolean existsGuestIdentityInReservation(String reservationId, String identityCard) throws SQLException;

    boolean existsGuestDetailForReservationAndGuest(String reservationId, String guestId) throws SQLException;

    int assignDetailForGuestIdentity(String reservationId, String identityCard, String detailId) throws SQLException;
}
