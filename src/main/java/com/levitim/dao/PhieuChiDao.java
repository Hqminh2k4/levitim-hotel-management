package com.levitim.dao;

import com.levitim.entity.PhieuChi;
import java.util.List;

public interface PhieuChiDao {
    List<PhieuChi> findByMaChiTietCaLam(String maChiTietCaLam);
    boolean create(PhieuChi phieuChi);
}
