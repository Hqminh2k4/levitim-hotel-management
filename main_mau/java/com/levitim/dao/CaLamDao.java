package com.levitim.dao;

import com.levitim.entity.CaLam;

import java.util.List;

public interface CaLamDao {
    List<CaLam> findAllActive();
    CaLam findById(String maCaLam);
    boolean create(CaLam caLam);
    boolean update(CaLam caLam);
    boolean deleteSoft(String maCaLam);
    boolean restore(String maCaLam);
}
