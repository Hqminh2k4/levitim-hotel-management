package com.levitim.dao.impl;

import com.levitim.dao.ChiTietHoaDonDao;
import com.levitim.entity.ChiTietHoaDon;
import com.levitim.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ChiTietHoaDonDaoImpl implements ChiTietHoaDonDao {

    @Override
    public List<ChiTietHoaDon> findByHoaDon(String maHoaDon) {
        List<ChiTietHoaDon> list = new ArrayList<>();
        String sql = "SELECT * FROM ChiTietHoaDon WHERE maHoaDon = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maHoaDon);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ChiTietHoaDon ct = new ChiTietHoaDon();
                    ct.setMaChiTietHoaDon(rs.getString("maChiTietHoaDon"));
                    ct.setMaHoaDon(rs.getString("maHoaDon"));
                    ct.setHangMuc(rs.getString("hangMuc"));
                    ct.setMoTa(rs.getString("moTa"));
                    ct.setDonGia(rs.getDouble("donGia"));
                    ct.setSoLuong(rs.getInt("soLuong"));
                    ct.setTienThueVAT(rs.getDouble("tienThueVAT"));
                    ct.setThanhTien(rs.getDouble("thanhTien"));
                    list.add(ct);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public boolean create(ChiTietHoaDon ct) {
        String sql = "INSERT INTO ChiTietHoaDon (maChiTietHoaDon, maHoaDon, hangMuc, moTa, donGia, soLuong, tienThueVAT, thanhTien) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, ct.getMaChiTietHoaDon());
            ps.setString(2, ct.getMaHoaDon());
            ps.setString(3, ct.getHangMuc());
            ps.setString(4, ct.getMoTa());
            ps.setDouble(5, ct.getDonGia());
            ps.setInt(6, ct.getSoLuong());
            ps.setDouble(7, ct.getTienThueVAT());
            ps.setDouble(8, ct.getThanhTien());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}
