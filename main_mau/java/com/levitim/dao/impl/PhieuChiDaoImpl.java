package com.levitim.dao.impl;

import com.levitim.dao.PhieuChiDao;
import com.levitim.entity.PhieuChi;
import com.levitim.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class PhieuChiDaoImpl implements PhieuChiDao {

    @Override
    public List<PhieuChi> findByMaChiTietCaLam(String maChiTietCaLam) {
        List<PhieuChi> list = new ArrayList<>();
        String sql = "SELECT * FROM PhieuChi WHERE maChiTietCaLam = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maChiTietCaLam);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PhieuChi pc = new PhieuChi();
                    pc.setMaPhieuChi(rs.getString("maPhieuChi"));
                    pc.setMaChiTietCaLam(rs.getString("maChiTietCaLam"));
                    pc.setMaNhanVien(rs.getString("maNhanVien"));
                    pc.setSoTienChi(rs.getDouble("soTienChi"));
                    
                    Timestamp nc = rs.getTimestamp("ngayChi");
                    if (nc != null) pc.setNgayChi(nc.toLocalDateTime());
                    
                    pc.setPhuongThucChi(rs.getString("phuongThucChi"));
                    pc.setGhiChu(rs.getString("ghiChu"));
                    list.add(pc);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public List<PhieuChi> findRecent(int limit) {
        List<PhieuChi> list = new ArrayList<>();
        String sql = "SELECT TOP (?) * FROM PhieuChi ORDER BY ngayChi DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PhieuChi pc = new PhieuChi();
                    pc.setMaPhieuChi(rs.getString("maPhieuChi"));
                    pc.setMaChiTietCaLam(rs.getString("maChiTietCaLam"));
                    pc.setMaNhanVien(rs.getString("maNhanVien"));
                    pc.setSoTienChi(rs.getDouble("soTienChi"));
                    Timestamp nc = rs.getTimestamp("ngayChi");
                    if (nc != null) pc.setNgayChi(nc.toLocalDateTime());
                    pc.setPhuongThucChi(rs.getString("phuongThucChi"));
                    pc.setGhiChu(rs.getString("ghiChu"));
                    list.add(pc);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public boolean create(PhieuChi phieuChi) {
        String sql = "INSERT INTO PhieuChi (maPhieuChi, maChiTietCaLam, maNhanVien, soTienChi, ngayChi, phuongThucChi, ghiChu) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phieuChi.getMaPhieuChi());
            ps.setString(2, phieuChi.getMaChiTietCaLam());
            ps.setString(3, phieuChi.getMaNhanVien());
            ps.setDouble(4, phieuChi.getSoTienChi());
            ps.setTimestamp(5, Timestamp.valueOf(phieuChi.getNgayChi()));
            ps.setString(6, phieuChi.getPhuongThucChi());
            ps.setString(7, phieuChi.getGhiChu());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}
