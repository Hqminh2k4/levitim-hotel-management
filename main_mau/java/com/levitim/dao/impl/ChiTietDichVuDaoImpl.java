package com.levitim.dao.impl;

import com.levitim.dao.ChiTietDichVuDao;
import com.levitim.entity.ChiTietDichVu;
import com.levitim.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class ChiTietDichVuDaoImpl implements ChiTietDichVuDao {

    @Override
    public List<ChiTietDichVu> findByChiTietPhieuDatPhong(String maChiTietPhieuDatPhong) {
        List<ChiTietDichVu> list = new ArrayList<>();
        String sql = "SELECT * FROM ChiTietDichVu WHERE maChiTietPhieuDatPhong = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maChiTietPhieuDatPhong);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ChiTietDichVu ctdv = new ChiTietDichVu();
                    ctdv.setMaChiTietPhieuDatPhong(rs.getString("maChiTietPhieuDatPhong"));
                    ctdv.setMaDichVu(rs.getString("maDichVu"));
                    ctdv.setSoLuong(rs.getInt("soLuong"));
                    
                    Timestamp t2 = rs.getTimestamp("thoiDiemSuDung");
                    if(t2 != null) ctdv.setThoiDiemSuDung(t2.toLocalDateTime());
                    
                    ctdv.setGhiChu(rs.getString("ghiChu"));
                    list.add(ctdv);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public boolean create(ChiTietDichVu chiTietDichVu) {
        String sql = "INSERT INTO ChiTietDichVu (maChiTietPhieuDatPhong, maDichVu, soLuong, thoiDiemSuDung, ghiChu) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, chiTietDichVu.getMaChiTietPhieuDatPhong());
            ps.setString(2, chiTietDichVu.getMaDichVu());
            ps.setInt(3, chiTietDichVu.getSoLuong());
            ps.setTimestamp(4, Timestamp.valueOf(chiTietDichVu.getThoiDiemSuDung()));
            ps.setString(5, chiTietDichVu.getGhiChu());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public boolean update(ChiTietDichVu chiTietDichVu) {
        String sql = "UPDATE ChiTietDichVu SET soLuong=?, thoiDiemSuDung=?, ghiChu=? WHERE maChiTietPhieuDatPhong=? AND maDichVu=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, chiTietDichVu.getSoLuong());
            ps.setTimestamp(2, Timestamp.valueOf(chiTietDichVu.getThoiDiemSuDung()));
            ps.setString(3, chiTietDichVu.getGhiChu());
            ps.setString(4, chiTietDichVu.getMaChiTietPhieuDatPhong());
            ps.setString(5, chiTietDichVu.getMaDichVu());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public boolean delete(String maChiTietPhieuDatPhong, String maDichVu) {
        String sql = "DELETE FROM ChiTietDichVu WHERE maChiTietPhieuDatPhong=? AND maDichVu=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maChiTietPhieuDatPhong);
            ps.setString(2, maDichVu);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}
