package com.levitim.dao;

import com.levitim.entity.ChiTietDichVu;
import java.util.List;

public interface ChiTietDichVuDao {
    List<ChiTietDichVu> findByChiTietPhieuDatPhong(String maChiTietPhieuDatPhong);
    boolean create(ChiTietDichVu chiTietDichVu);
    boolean update(ChiTietDichVu chiTietDichVu);
    boolean delete(String maChiTietPhieuDatPhong, String maDichVu);
}
