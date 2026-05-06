package com.levitim.dao;

import com.levitim.entity.ChiTietHoaDon;
import java.util.List;

public interface ChiTietHoaDonDao {
    List<ChiTietHoaDon> findByHoaDon(String maHoaDon);
    boolean create(ChiTietHoaDon ct);
}
