package com.levitim.dao.impl;

import com.levitim.dao.NhanVienDao;
import com.levitim.entity.NhanVien;
import com.levitim.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

public class NhanVienDaoImpl implements NhanVienDao {
    @Override
    public NhanVien findById(String maNhanVien) {
        String sql = "SELECT * FROM NhanVien WHERE maNhanVien = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maNhanVien);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    NhanVien nv = new NhanVien();
                    nv.setMaNhanVien(rs.getString("maNhanVien"));
                    nv.setHoTenNhanVien(rs.getString("hoTenNhanVien"));
                    nv.setCccd(rs.getString("cccd"));
                    nv.setSoDienThoai(rs.getString("soDienThoai"));
                    nv.setEmail(rs.getString("email"));
                    nv.setChucVu(rs.getString("chucVu"));
                    nv.setTrangThaiLamViec(rs.getString("trangThaiLamViec"));
                    
                    Timestamp ns = rs.getTimestamp("ngaySinh");
                    if (ns != null) nv.setNgaySinh(ns.toLocalDateTime());
                    
                    Timestamp nbd = rs.getTimestamp("ngayBatDauLam");
                    if (nbd != null) nv.setNgayBatDauLam(nbd.toLocalDateTime());
                    
                    Timestamp nkt = rs.getTimestamp("ngayKetThucHopDong");
                    if (nkt != null) nv.setNgayKetThucHopDong(nkt.toLocalDateTime());
                    
                    nv.setGioiTinh(rs.getBoolean("gioiTinh"));
                    return nv;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
}
