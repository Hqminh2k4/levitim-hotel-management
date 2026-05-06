package com.levitim.dao.interfaces;

import com.levitim.entities.Promotion;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface IPromotionDAO {

    List<Promotion> findAllOrdered() throws SQLException;

    Optional<Promotion> findByCode(String promoCode) throws SQLException;

    void insert(Promotion p) throws SQLException;

    int update(Promotion p) throws SQLException;

    int deleteByCode(String promoCode) throws SQLException;
}
