package com.levitim.dao;

import com.levitim.entity.PhuThu;
import java.util.List;

public interface PhuThuDao {
    List<PhuThu> findByLoaiPhong(String maLoaiPhong);
    PhuThu findByType(String maLoaiPhong, String loaiPhuThu);
}
