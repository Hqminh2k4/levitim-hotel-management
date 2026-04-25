package com.levitim.dao.impl;

import com.levitim.dao.PhongDao;
import com.levitim.entity.Phong;
import com.levitim.utils.DBConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PhongDaoImpl implements PhongDao {
    @Override
    public List<Phong> findAll() {
        List<Phong> list = new ArrayList<>();
        String sql = "SELECT * FROM Phong";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Phong(rs.getString("maPhong"), rs.getString("tenPhong"), rs.getString("loaiPhong"), rs.getString("trangThai")));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public Phong findById(String maPhong) {
        String sql = "SELECT * FROM Phong WHERE maPhong = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maPhong);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Phong(rs.getString("maPhong"), rs.getString("tenPhong"), rs.getString("loaiPhong"), rs.getString("trangThai"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public List<Phong> findByLoaiPhong(String maLoaiPhong) {
        List<Phong> list = new ArrayList<>();
        String sql = "SELECT * FROM Phong WHERE loaiPhong = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maLoaiPhong);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Phong(rs.getString("maPhong"), rs.getString("tenPhong"), rs.getString("loaiPhong"), rs.getString("trangThai")));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public boolean updateStatus(String maPhong, String trangThai) {
        String sql = "UPDATE Phong SET trangThai = ? WHERE maPhong = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, trangThai);
            ps.setString(2, maPhong);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}
