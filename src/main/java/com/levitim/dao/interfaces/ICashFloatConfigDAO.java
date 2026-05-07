package com.levitim.dao.interfaces;

import com.levitim.entities.CashFloatConfig;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface ICashFloatConfigDAO {

    List<CashFloatConfig> findAllOrdered() throws SQLException;

    Optional<CashFloatConfig> findById(String configId) throws SQLException;

    void insert(CashFloatConfig config) throws SQLException;

    int update(CashFloatConfig config) throws SQLException;

    int deleteById(String configId) throws SQLException;
}
