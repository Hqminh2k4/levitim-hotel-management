package com.levitim.dao;

import com.levitim.entity.LoaiPhong;
import java.util.List;

public interface LoaiPhongDao {
    List<LoaiPhong> findAll();
    LoaiPhong findById(String maLoaiPhong);
    boolean save(LoaiPhong lp);
    boolean update(LoaiPhong lp);
    boolean delete(String maLoaiPhong);
}
