package com.levitim.dao;

import com.levitim.entity.BangGia;
import java.util.List;

public interface BangGiaDao {
    List<BangGia> findByLoaiPhong(String maLoaiPhong);
    BangGia findPrice(String maLoaiPhong, String loaiThue);
    boolean save(BangGia bg);
}
