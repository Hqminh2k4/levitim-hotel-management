package com.levitim.dao.impl;

import com.levitim.dao.interfaces.IDamageSurchargeDetailDAO;
import com.levitim.entities.DamageSurchargeDetail;

import java.sql.SQLException;
import java.util.Optional;

public class DamageSurchargeDetailDAO implements IDamageSurchargeDetailDAO {

    @Override
    public Optional<DamageSurchargeDetail> findById(String detailId) throws SQLException {
        return Optional.empty();
    }
}
