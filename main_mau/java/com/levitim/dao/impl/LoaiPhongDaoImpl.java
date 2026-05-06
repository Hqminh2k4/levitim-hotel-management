package com.levitim.dao.impl;

import com.levitim.dao.LoaiPhongDao;
import com.levitim.entity.LoaiPhong;
import com.levitim.utils.DBConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class LoaiPhongDaoImpl implements LoaiPhongDao {
    @Override
    public List<LoaiPhong> findAll() {
        List<LoaiPhong> list = new ArrayList<>();
        String sql = "SELECT * FROM LoaiPhong WHERE trangThaiKinhDoanh = 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new LoaiPhong(rs.getString("maLoaiPhong"), rs.getString("tenLoaiPhong"), rs.getInt("soLuongKhachToiDa"), rs.getBoolean("trangThaiKinhDoanh")));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public LoaiPhong findById(String maLoaiPhong) {
        String sql = "SELECT * FROM LoaiPhong WHERE maLoaiPhong = ? AND trangThaiKinhDoanh = 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maLoaiPhong);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new LoaiPhong(rs.getString("maLoaiPhong"), rs.getString("tenLoaiPhong"), rs.getInt("soLuongKhachToiDa"), rs.getBoolean("trangThaiKinhDoanh"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public boolean save(LoaiPhong lp) {
        String sql = "INSERT INTO LoaiPhong (maLoaiPhong, tenLoaiPhong, soLuongKhachToiDa, trangThaiKinhDoanh) VALUES (?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, lp.getMaLoaiPhong());
            ps.setString(2, lp.getTenLoaiPhong());
            ps.setInt(3, lp.getSoLuongKhachToiDa());
            ps.setBoolean(4, lp.isTrangThaiKinhDoanh());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public boolean update(LoaiPhong lp) {
        String sql = "UPDATE LoaiPhong SET tenLoaiPhong = ?, soLuongKhachToiDa = ? WHERE maLoaiPhong = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, lp.getTenLoaiPhong());
            ps.setInt(2, lp.getSoLuongKhachToiDa());
            ps.setString(3, lp.getMaLoaiPhong());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public boolean delete(String maLoaiPhong) {
        String sql = "UPDATE LoaiPhong SET trangThaiKinhDoanh = 0 WHERE maLoaiPhong = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maLoaiPhong);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}
