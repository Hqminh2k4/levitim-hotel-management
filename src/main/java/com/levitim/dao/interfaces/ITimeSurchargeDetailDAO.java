package com.levitim.dao.interfaces;

import com.levitim.entities.TimeSurchargeDetail;

import java.sql.SQLException;
import java.util.Optional;

public interface ITimeSurchargeDetailDAO {

    Optional<TimeSurchargeDetail> findById(String detailId) throws SQLException;
}
