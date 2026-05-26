package com.levitim.dao.interfaces;

import java.math.BigDecimal;
import com.levitim.entities.RoomChangeRecord;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

public interface IRoomChangeRecordDAO {

    void insert(String recordId,
                String reservationDetailId,
                String oldRoomId,
                String newRoomId,
                BigDecimal oldUnitPrice,
                BigDecimal newUnitPrice,
                String remarks,
                LocalDateTime effectiveFrom,
                LocalDateTime createdAt,
                String staffId) throws SQLException;

    List<RoomChangeRecord> findByReservationId(String reservationId) throws SQLException;
}
