package com.levitim.dao.impl;

import com.levitim.dao.DichVuDao;
import com.levitim.entity.DichVu;
import com.levitim.utils.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class DichVuDaoImpl implements DichVuDao {
    @Override
    public List<DichVu> findActiveServices() {
        List<DichVu> list = new ArrayList<>();
        String sql = "SELECT * FROM DichVu WHERE trangThaiKinhDoanh = 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                DichVu dv = new DichVu();
                dv.setMaDichVu(rs.getString("maDichVu"));
                dv.setTenDichVu(rs.getString("tenDichVu"));
                dv.setDonGia(rs.getDouble("donGia"));
                dv.setTrangThai(rs.getString("trangThai"));
                dv.setSoLuongTonKho(rs.getInt("soLuongTonKho"));
                dv.setTrangThaiKinhDoanh(rs.getBoolean("trangThaiKinhDoanh"));
                list.add(dv);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }
}
