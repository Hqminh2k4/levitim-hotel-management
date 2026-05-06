package com.levitim.dao;

import com.levitim.entity.PhieuDoiPhong;

import java.util.List;

public interface PhieuDoiPhongDao {
    boolean create(PhieuDoiPhong phieuDoiPhong);

    List<PhieuDoiPhong> findByMaPhieuDatPhong(String maPhieuDatPhong);
}
