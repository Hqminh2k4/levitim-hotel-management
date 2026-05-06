package com.levitim.dao;

import com.levitim.entity.Phong;
import java.util.List;

public interface PhongDao {
    List<Phong> findAll();
    Phong findById(String maPhong);
    List<Phong> findByLoaiPhong(String maLoaiPhong);
    boolean updateStatus(String maPhong, String trangThai);
}
