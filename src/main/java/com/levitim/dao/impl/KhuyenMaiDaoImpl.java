package com.levitim.dao.impl;

import com.levitim.dao.KhuyenMaiDao;
import com.levitim.entity.KhuyenMai;
import com.levitim.utils.DBConnection;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class KhuyenMaiDaoImpl implements KhuyenMaiDao {
    @Override
    public List<KhuyenMai> findAllActive() {
        List<KhuyenMai> list = new ArrayList<>();
        String sql = "SELECT * FROM KhuyenMai WHERE ngayApDung <= GETDATE() AND ngayKetThuc >= GETDATE() AND trangThaiPhatHanh = 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                LocalDateTime start = rs.getTimestamp("ngayApDung") != null ? rs.getTimestamp("ngayApDung").toLocalDateTime() : null;
                LocalDateTime end = rs.getTimestamp("ngayKetThuc") != null ? rs.getTimestamp("ngayKetThuc").toLocalDateTime() : null;
                list.add(new KhuyenMai(rs.getString("maKhuyenMai"), rs.getString("tenKhuyenMai"), start, end, rs.getDouble("phanTramGiamGia"), rs.getString("dieuKienApDung"), rs.getBoolean("trangThaiPhatHanh")));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public KhuyenMai findById(String maKhuyenMai) {
        String sql = "SELECT * FROM KhuyenMai WHERE maKhuyenMai = ? AND trangThaiPhatHanh = 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maKhuyenMai);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    LocalDateTime start = rs.getTimestamp("ngayApDung") != null ? rs.getTimestamp("ngayApDung").toLocalDateTime() : null;
                    LocalDateTime end = rs.getTimestamp("ngayKetThuc") != null ? rs.getTimestamp("ngayKetThuc").toLocalDateTime() : null;
                    return new KhuyenMai(rs.getString("maKhuyenMai"), rs.getString("tenKhuyenMai"), start, end, rs.getDouble("phanTramGiamGia"), rs.getString("dieuKienApDung"), rs.getBoolean("trangThaiPhatHanh"));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
}
