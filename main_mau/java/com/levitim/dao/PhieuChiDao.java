package com.levitim.dao;

import com.levitim.entity.PhieuChi;
import java.util.List;

public interface PhieuChiDao {
    List<PhieuChi> findByMaChiTietCaLam(String maChiTietCaLam);
    List<PhieuChi> findRecent(int limit);
    boolean create(PhieuChi phieuChi);
}
