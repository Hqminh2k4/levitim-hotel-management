package com.levitim.dao.interfaces;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;

public interface IStayExtensionDAO {

    void insert(String extensionId,
                String reservationDetailId,
                LocalDateTime oldCheckOutTime,
                LocalDateTime newCheckOutTime,
                BigDecimal oldPrice,
                BigDecimal newPrice,
                LocalDateTime createdAt,
                String createdByStaffId,
                String remarks) throws SQLException;
}
