package com.levitim.dao;

import com.levitim.entity.CauHinhTienDinhMucCa;
import java.util.List;

public interface CauHinhTienDinhMucCaDao {
    List<CauHinhTienDinhMucCa> findAll();
    CauHinhTienDinhMucCa findById(String maCauHinh);
    boolean create(CauHinhTienDinhMucCa cauHinh);
    boolean update(CauHinhTienDinhMucCa cauHinh);
}
