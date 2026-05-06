package com.levitim.dao.interfaces;

import com.levitim.entities.Staff;

import java.sql.SQLException;
import java.util.List;

public interface IStaffDAO {

    Staff findById(String staffId) throws SQLException;

    Staff findByEmailIgnoreCase(String email) throws SQLException;

    List<Staff> findAllOrdered() throws SQLException;

    void insert(Staff staff) throws SQLException;

    int update(Staff staff) throws SQLException;

    int deleteById(String staffId) throws SQLException;
}
