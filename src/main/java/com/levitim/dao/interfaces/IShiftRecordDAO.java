package com.levitim.dao.interfaces;

import java.sql.SQLException;
import java.util.Optional;

public interface IShiftRecordDAO {

    /**
     * Ca đang mở: đã mở ca ({@code actualOpenTime} not null) và chưa đóng ({@code actualCloseTime} null).
     */
    Optional<String> findOpenRecordIdForStaff(String staffId) throws SQLException;
}
