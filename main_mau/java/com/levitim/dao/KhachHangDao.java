package com.levitim.dao;

import com.levitim.entity.KhachHang;
import java.util.List;

public interface KhachHangDao {
    KhachHang findByPhone(String phone);
    KhachHang findByCitizenId(String citizenId);
    List<KhachHang> findAll();
    boolean add(KhachHang kh);
    boolean update(KhachHang kh);
    String generateNextMaKH();
    KhachHang getLatestCustomer();
}
