package com.levitim.dao.impl;

import com.levitim.dao.interfaces.ITimeSurchargeDetailDAO;
import com.levitim.entities.TimeSurchargeDetail;

import java.sql.SQLException;
import java.util.Optional;

public class TimeSurchargeDetailDAO implements ITimeSurchargeDetailDAO {

    @Override
    public Optional<TimeSurchargeDetail> findById(String detailId) throws SQLException {
        return Optional.empty();
    }
}
