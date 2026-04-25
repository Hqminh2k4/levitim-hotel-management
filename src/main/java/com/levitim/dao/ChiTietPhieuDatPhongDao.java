package com.levitim.dao;

import com.levitim.entity.ChiTietPhieuDatPhong;
import java.util.List;

public interface ChiTietPhieuDatPhongDao {
    List<ChiTietPhieuDatPhong> findByMaPhieuDatPhong(String maPhieuDatPhong);
    String findIdByMaPhieuDatPhongAndMaPhong(String maPhieuDatPhong, String maPhong);
    boolean create(ChiTietPhieuDatPhong ct);
    boolean update(ChiTietPhieuDatPhong ct);
}
