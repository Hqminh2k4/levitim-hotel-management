package com.levitim.dao.impl;

import com.levitim.dao.PhieuHoanTienDao;
import com.levitim.entity.PhieuHoanTien;
import com.levitim.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class PhieuHoanTienDaoImpl implements PhieuHoanTienDao {

    @Override
    public List<PhieuHoanTien> findByMaPhieuThu(String maPhieuThu) {
        List<PhieuHoanTien> list = new ArrayList<>();
        String sql = "SELECT * FROM PhieuHoanTien WHERE maPhieuThu = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maPhieuThu);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PhieuHoanTien pt = new PhieuHoanTien();
                    pt.setMaPhieuHoanTien(rs.getString("maPhieuHoanTien"));
                    pt.setMaNhanVien(rs.getString("maNhanVien"));
                    pt.setMaPhieuThu(rs.getString("maPhieuThu"));
                    pt.setSoTienHoan(rs.getDouble("soTienHoan"));
                    
                    Timestamp nt = rs.getTimestamp("ngayHoan");
                    if (nt != null) pt.setNgayHoan(nt.toLocalDateTime());
                    
                    pt.setPhuongThucHoan(rs.getString("phuongThucHoan"));
                    pt.setGhiChu(rs.getString("ghiChu"));
                    list.add(pt);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public List<PhieuHoanTien> findRecent(int limit) {
        List<PhieuHoanTien> list = new ArrayList<>();
        String sql = "SELECT TOP (?) * FROM PhieuHoanTien ORDER BY ngayHoan DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PhieuHoanTien pt = new PhieuHoanTien();
                    pt.setMaPhieuHoanTien(rs.getString("maPhieuHoanTien"));
                    pt.setMaNhanVien(rs.getString("maNhanVien"));
                    pt.setMaPhieuThu(rs.getString("maPhieuThu"));
                    pt.setSoTienHoan(rs.getDouble("soTienHoan"));
                    Timestamp nt = rs.getTimestamp("ngayHoan");
                    if (nt != null) pt.setNgayHoan(nt.toLocalDateTime());
                    pt.setPhuongThucHoan(rs.getString("phuongThucHoan"));
                    pt.setGhiChu(rs.getString("ghiChu"));
                    list.add(pt);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public boolean create(PhieuHoanTien phieu) {
        String sql = "INSERT INTO PhieuHoanTien (maPhieuHoanTien, maNhanVien, maPhieuThu, soTienHoan, ngayHoan, phuongThucHoan, ghiChu) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phieu.getMaPhieuHoanTien());
            ps.setString(2, phieu.getMaNhanVien());
            ps.setString(3, phieu.getMaPhieuThu());
            ps.setDouble(4, phieu.getSoTienHoan());
            ps.setTimestamp(5, Timestamp.valueOf(phieu.getNgayHoan()));
            ps.setString(6, phieu.getPhuongThucHoan());
            ps.setString(7, phieu.getGhiChu());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}
