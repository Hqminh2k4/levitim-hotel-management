package com.levitim.dao.impl;

import com.levitim.dao.BangGiaDao;
import com.levitim.entity.BangGia;
import com.levitim.utils.DBConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BangGiaDaoImpl implements BangGiaDao {
    @Override
    public List<BangGia> findByLoaiPhong(String maLoaiPhong) {
        List<BangGia> list = new ArrayList<>();
        String sql = "SELECT * FROM BangGia WHERE maLoaiPhong = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maLoaiPhong);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new BangGia(rs.getString("maBangGia"), rs.getString("maLoaiPhong"), rs.getString("loaiThue"), rs.getDouble("donGia")));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public BangGia findPrice(String maLoaiPhong, String loaiThue) {
        String sql = "SELECT * FROM BangGia WHERE maLoaiPhong = ? AND loaiThue = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maLoaiPhong);
            ps.setString(2, loaiThue);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new BangGia(rs.getString("maBangGia"), rs.getString("maLoaiPhong"), rs.getString("loaiThue"), rs.getDouble("donGia"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public boolean save(BangGia bg) {
        String sql = "INSERT INTO BangGia (maBangGia, maLoaiPhong, loaiThue, donGia) VALUES (?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, bg.getMaBangGia());
            ps.setString(2, bg.getMaLoaiPhong());
            ps.setString(3, bg.getLoaiThue());
            ps.setDouble(4, bg.getDonGia());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}
