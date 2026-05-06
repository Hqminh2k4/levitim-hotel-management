package com.levitim.dao;

import com.levitim.entity.PhieuHoanTien;
import java.util.List;

public interface PhieuHoanTienDao {
    List<PhieuHoanTien> findByMaPhieuThu(String maPhieuThu);
    List<PhieuHoanTien> findRecent(int limit);
    boolean create(PhieuHoanTien pc);
}
