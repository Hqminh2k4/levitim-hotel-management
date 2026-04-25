package com.levitim.dao;

import com.levitim.entity.PhieuHoanTien;
import java.util.List;

public interface PhieuHoanTienDao {
    List<PhieuHoanTien> findByMaPhieuThu(String maPhieuThu);
    boolean create(PhieuHoanTien pc);
}
