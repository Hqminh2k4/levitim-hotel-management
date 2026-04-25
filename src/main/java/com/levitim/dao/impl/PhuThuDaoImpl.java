package com.levitim.dao.impl;

import com.levitim.dao.PhuThuDao;
import com.levitim.entity.PhuThu;
import com.levitim.utils.DBConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PhuThuDaoImpl implements PhuThuDao {
    @Override
    public List<PhuThu> findByLoaiPhong(String maLoaiPhong) {
        List<PhuThu> list = new ArrayList<>();
        String sql = "SELECT * FROM PhuThu WHERE maLoaiPhong = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maLoaiPhong);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new PhuThu(rs.getString("maPhuThu"), rs.getString("tenPhuThu"), rs.getString("maLoaiPhong"), rs.getString("loaiPhuThu"), rs.getDouble("donGia"), rs.getString("ghiChu")));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public PhuThu findByType(String maLoaiPhong, String loaiPhuThu) {
        String sql = "SELECT * FROM PhuThu WHERE maLoaiPhong = ? AND loaiPhuThu = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maLoaiPhong);
            ps.setString(2, loaiPhuThu);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new PhuThu(rs.getString("maPhuThu"), rs.getString("tenPhuThu"), rs.getString("maLoaiPhong"), rs.getString("loaiPhuThu"), rs.getDouble("donGia"), rs.getString("ghiChu"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
}
