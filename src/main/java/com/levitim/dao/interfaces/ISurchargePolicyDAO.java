package com.levitim.dao.interfaces;

import com.levitim.entities.SurchargePolicy;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ISurchargePolicyDAO {

    Optional<SurchargePolicy> findEffective(String roomTypeId, String surchargeType, LocalDateTime at) throws SQLException;

    List<SurchargePolicy> findAllOrdered() throws SQLException;

    void insert(SurchargePolicy p) throws SQLException;

    int update(SurchargePolicy p) throws SQLException;

    int deleteById(String policyId) throws SQLException;
}
