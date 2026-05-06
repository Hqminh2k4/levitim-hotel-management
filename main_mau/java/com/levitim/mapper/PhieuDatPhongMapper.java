package com.levitim.mapper;

import com.levitim.entity.PhieuDatPhong;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

public final class PhieuDatPhongMapper {
    private PhieuDatPhongMapper() {
    }

    public static PhieuDatPhong fromResultSet(ResultSet rs) throws SQLException {
        PhieuDatPhong phieu = new PhieuDatPhong();
        phieu.setMaPhieuDatPhong(rs.getString("maPhieuDatPhong"));

        Timestamp ngayDat = rs.getTimestamp("ngayDat");
        if (ngayDat != null) {
            phieu.setNgayDat(ngayDat.toLocalDateTime());
        }

        Timestamp ngayNhan = rs.getTimestamp("thoiGianNhanDuKien");
        if (ngayNhan != null) {
            phieu.setThoiGianNhanDuKien(ngayNhan.toLocalDateTime());
        }

        Timestamp ngayTra = rs.getTimestamp("thoiGianTraDuKien");
        if (ngayTra != null) {
            phieu.setThoiGianTraDuKien(ngayTra.toLocalDateTime());
        }

        phieu.setKhachHangDaiDien(rs.getString("khachHangDaiDien"));
        phieu.setSoNguoi(rs.getInt("soNguoi"));
        phieu.setGhiChu(rs.getString("ghiChu"));
        phieu.setLoaiKH(rs.getString("loaiKH"));
        phieu.setTrangThai(rs.getString("trangThai"));
        return phieu;
    }
}
