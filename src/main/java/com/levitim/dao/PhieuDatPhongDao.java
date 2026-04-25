package com.levitim.dao;

import com.levitim.entity.ChiTietPhieuDatPhong;
import com.levitim.entity.PhieuDatPhong;

public interface PhieuDatPhongDao {
    boolean saveBooking(PhieuDatPhong phieuDatPhong, ChiTietPhieuDatPhong chiTietPhieuDatPhong, double tienCoc);
    boolean checkIn(String maPhieuDatPhong, String maPhong, String maKhachHang);
    boolean cancelPendingRoom(String maPhieuDatPhong, String maPhong, String maChiTietCaLam, String maNhanVien);
    boolean markNoShow(String maPhieuDatPhong, String maPhong, boolean allRooms);
    PhieuDatPhong findById(String maPhieuDatPhong);
}

