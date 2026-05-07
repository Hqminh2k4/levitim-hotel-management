package com.levitim.dao.interfaces;

import com.levitim.entities.Shift;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface IShiftDAO {

    List<Shift> findAllOrdered() throws SQLException;

    Optional<Shift> findById(String shiftId) throws SQLException;

    void insert(Shift shift) throws SQLException;

    int update(Shift shift) throws SQLException;

    int deactivateById(String shiftId) throws SQLException;
}
