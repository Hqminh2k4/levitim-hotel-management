package com.levitim.dao.interfaces;

import com.levitim.entities.ExtraService;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface IExtraServiceDAO {

    List<ExtraService> findActiveBillable() throws SQLException;

    List<ExtraService> findAllOrdered() throws SQLException;

    Optional<ExtraService> findById(String serviceId) throws SQLException;

    void insert(ExtraService e) throws SQLException;

    int update(ExtraService e) throws SQLException;

    int deleteById(String serviceId) throws SQLException;
}
