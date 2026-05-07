package com.levitim.dao.interfaces;

import com.levitim.entities.ShiftRecord;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface IShiftRecordDAO {

    List<ShiftRecord> findAllOrdered() throws SQLException;

    Optional<ShiftRecord> findById(String recordId) throws SQLException;

    void insert(ShiftRecord record) throws SQLException;

    int update(ShiftRecord record) throws SQLException;

    int deleteById(String recordId) throws SQLException;

    boolean existsAssignment(String staffId, String shiftId, LocalDateTime workingDate, String excludingRecordId) throws SQLException;

    /**
     * Ca đang mở: đã mở ca ({@code actualOpenTime} not null) và chưa đóng ({@code actualCloseTime} null).
     */
    Optional<String> findOpenRecordIdForStaff(String staffId) throws SQLException;

    Optional<String> findLatestOpenRecordId() throws SQLException;
}
