package com.levitim.dao.interfaces;

import com.levitim.entities.DamageSurchargeDetail;

import java.sql.SQLException;
import java.util.Optional;

public interface IDamageSurchargeDetailDAO {

    Optional<DamageSurchargeDetail> findById(String detailId) throws SQLException;
}
