package com.levitim.dao.interfaces;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;

public interface IRoomChangeRecordDAO {

    void insert(String recordId,
                String reservationDetailId,
                String oldRoomId,
                String newRoomId,
                BigDecimal oldUnitPrice,
                BigDecimal newUnitPrice,
                String remarks,
                LocalDateTime createdAt,
                String staffId) throws SQLException;
}
