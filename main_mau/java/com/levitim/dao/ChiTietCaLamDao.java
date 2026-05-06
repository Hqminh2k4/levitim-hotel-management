package com.levitim.dao;

import com.levitim.entity.ChiTietCaLam;
import java.util.List;

public interface ChiTietCaLamDao {
    List<ChiTietCaLam> findByMaNhanVien(String maNhanVien);
    ChiTietCaLam findCurrentShift(String maNhanVien);
    ChiTietCaLam findById(String maChiTietCaLam);
    boolean create(ChiTietCaLam ctcl);
    boolean update(ChiTietCaLam ctcl);
    double getPreviousShiftBalance();
    double calculateTotalRevenue(String maChiTietCaLam);
}
