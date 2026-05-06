package com.levitim.dao;

import com.levitim.entity.KhuyenMai;
import java.util.List;

public interface KhuyenMaiDao {
    List<KhuyenMai> findAllActive();
    KhuyenMai findById(String maKhuyenMai);
}
