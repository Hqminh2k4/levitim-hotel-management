package com.levitim.mapper;

import com.levitim.entity.KhachHang;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

public final class KhachHangMapper {
    private KhachHangMapper() {
    }

    public static KhachHang fromResultSet(ResultSet rs) throws SQLException {
        KhachHang kh = new KhachHang();
        kh.setMaKH(rs.getString("maKH"));
        kh.setHoTenKH(rs.getString("hoTenKH"));
        kh.setCccd(rs.getString("cccd"));
        kh.setSoDienThoai(rs.getString("soDienThoai"));
        kh.setDiaChi(rs.getString("diaChi"));
        kh.setGioiTinh((Boolean) rs.getObject("gioiTinh"));
        Timestamp ts = rs.getTimestamp("ngaySinh");
        if (ts != null) {
            kh.setNgaySinh(ts.toLocalDateTime());
        }
        kh.setQuocTich(rs.getString("quocTich"));
        return kh;
    }
}
