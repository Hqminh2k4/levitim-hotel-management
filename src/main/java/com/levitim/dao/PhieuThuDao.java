package com.levitim.dao;

import com.levitim.entity.PhieuThu;
import java.util.List;

public interface PhieuThuDao {
    List<PhieuThu> findByMaChiTietPDP(String maChiTietPDP);
    boolean create(PhieuThu phieuThu);
    boolean updateHoaDon(String maPhieuThu, String hoaDon);
}
