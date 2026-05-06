package com.levitim.dao.interfaces;

import com.levitim.dto.booking.DepositDraftLine;

import java.sql.SQLException;
import java.util.List;

public interface IDepositReceiptDraftDAO {

    void replaceDraftsForReservation(String reservationId, List<DepositDraftLine> lines) throws SQLException;

    void deleteByReservationId(String reservationId) throws SQLException;
}
