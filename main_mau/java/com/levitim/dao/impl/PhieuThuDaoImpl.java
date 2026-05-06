package com.levitim.dao.impl;

import com.levitim.dao.PhieuThuDao;
import com.levitim.entity.PhieuThu;
import com.levitim.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class PhieuThuDaoImpl implements PhieuThuDao {

    @Override
    public List<PhieuThu> findByMaChiTietPDP(String maChiTietPDP) {
        List<PhieuThu> list = new ArrayList<>();
        String sql = "SELECT * FROM PhieuThu WHERE maChiTietPDP = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maChiTietPDP);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PhieuThu pt = new PhieuThu();
                    pt.setMaPhieuThu(rs.getString("maPhieuThu"));
                    pt.setMaNhanVienLap(rs.getString("maNhanVienLap"));
                    pt.setMaChiTietPDP(rs.getString("maChiTietPDP"));
                    pt.setSoTienCoc(rs.getDouble("soTienCoc"));
                    
                    Timestamp nt = rs.getTimestamp("ngayThanhToan");
                    if (nt != null) pt.setNgayThanhToan(nt.toLocalDateTime());
                    
                    pt.setPhuongThucThanhToan(rs.getString("phuongThucThanhToan"));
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
    public List<PhieuThu> findRecent(int limit) {
        List<PhieuThu> list = new ArrayList<>();
        String sql = "SELECT TOP (?) * FROM PhieuThu ORDER BY ngayThanhToan DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PhieuThu pt = new PhieuThu();
                    pt.setMaPhieuThu(rs.getString("maPhieuThu"));
                    pt.setMaNhanVienLap(rs.getString("maNhanVienLap"));
                    pt.setMaChiTietPDP(rs.getString("maChiTietPDP"));
                    pt.setSoTienCoc(rs.getDouble("soTienCoc"));
                    Timestamp nt = rs.getTimestamp("ngayThanhToan");
                    if (nt != null) pt.setNgayThanhToan(nt.toLocalDateTime());
                    pt.setPhuongThucThanhToan(rs.getString("phuongThucThanhToan"));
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
    public boolean create(PhieuThu phieuThu) {
        String sql = "INSERT INTO PhieuThu (maPhieuThu, maNhanVienLap, maChiTietPDP, soTienCoc, ngayThanhToan, phuongThucThanhToan, ghiChu) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phieuThu.getMaPhieuThu());
            ps.setString(2, phieuThu.getMaNhanVienLap());
            ps.setString(3, phieuThu.getMaChiTietPDP());
            ps.setDouble(4, phieuThu.getSoTienCoc());
            ps.setTimestamp(5, Timestamp.valueOf(phieuThu.getNgayThanhToan()));
            ps.setString(6, phieuThu.getPhuongThucThanhToan());
            ps.setString(7, phieuThu.getGhiChu());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public boolean updateHoaDon(String maPhieuThu, String hoaDon) {
        // Legacy hook retained for compatibility. Current schema no longer stores hoaDon in PhieuThu.
        return true;
    }
}
