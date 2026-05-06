package com.levitim.dao.impl;

import com.levitim.dao.CaLamDao;
import com.levitim.entity.CaLam;
import com.levitim.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class CaLamDaoImpl implements CaLamDao {

    @Override
    public List<CaLam> findAllActive() {
        List<CaLam> list = new ArrayList<>();
        String sql = "SELECT * FROM CaLam WHERE trangThai = 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new CaLam(
                        rs.getString("maCaLam"),
                        rs.getTimestamp("gioNhanCa").toLocalDateTime(),
                        rs.getTimestamp("gioKetCa").toLocalDateTime(),
                        rs.getBoolean("trangThai")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public CaLam findById(String maCaLam) {
        String sql = "SELECT * FROM CaLam WHERE maCaLam = ? AND trangThai = 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maCaLam);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new CaLam(
                            rs.getString("maCaLam"),
                            rs.getTimestamp("gioNhanCa").toLocalDateTime(),
                            rs.getTimestamp("gioKetCa").toLocalDateTime(),
                            rs.getBoolean("trangThai")
                    );
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public boolean create(CaLam caLam) {
        String sql = "INSERT INTO CaLam (maCaLam, gioNhanCa, gioKetCa, trangThai) VALUES (?, ?, ?, 1)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, caLam.getMaCaLam());
            ps.setTimestamp(2, java.sql.Timestamp.valueOf(caLam.getGioNhanCa()));
            ps.setTimestamp(3, java.sql.Timestamp.valueOf(caLam.getGioKetCa()));
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public boolean update(CaLam caLam) {
        String sql = "UPDATE CaLam SET gioNhanCa = ?, gioKetCa = ? WHERE maCaLam = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, java.sql.Timestamp.valueOf(caLam.getGioNhanCa()));
            ps.setTimestamp(2, java.sql.Timestamp.valueOf(caLam.getGioKetCa()));
            ps.setString(3, caLam.getMaCaLam());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public boolean deleteSoft(String maCaLam) {
        String sql = "UPDATE CaLam SET trangThai = 0 WHERE maCaLam = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maCaLam);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public boolean restore(String maCaLam) {
        String sql = "UPDATE CaLam SET trangThai = 1 WHERE maCaLam = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maCaLam);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}
