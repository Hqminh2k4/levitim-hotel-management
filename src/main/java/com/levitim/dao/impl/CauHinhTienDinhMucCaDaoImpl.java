package com.levitim.dao.impl;

import com.levitim.dao.CauHinhTienDinhMucCaDao;
import com.levitim.entity.CauHinhTienDinhMucCa;
import com.levitim.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class CauHinhTienDinhMucCaDaoImpl implements CauHinhTienDinhMucCaDao {

    @Override
    public List<CauHinhTienDinhMucCa> findAll() {
        List<CauHinhTienDinhMucCa> list = new ArrayList<>();
        String sql = "SELECT * FROM CauHinhTienDinhMucCa";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public CauHinhTienDinhMucCa findById(String maCauHinh) {
        String sql = "SELECT * FROM CauHinhTienDinhMucCa WHERE maCauHinh = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maCauHinh);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public boolean create(CauHinhTienDinhMucCa cauHinh) {
        String sql = "INSERT INTO CauHinhTienDinhMucCa (maCauHinh, soTienDinhMuc, ngayApDung, ngayKetThuc, trangThai, ghiChu) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, cauHinh.getMaCauHinh());
            ps.setDouble(2, cauHinh.getSoTienDinhMuc());
            ps.setTimestamp(3, Timestamp.valueOf(cauHinh.getNgayApDung()));
            
            if (cauHinh.getNgayKetThuc() != null) ps.setTimestamp(4, Timestamp.valueOf(cauHinh.getNgayKetThuc()));
            else ps.setNull(4, java.sql.Types.TIMESTAMP);
            
            ps.setBoolean(5, cauHinh.isTrangThai());
            ps.setString(6, cauHinh.getGhiChu());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public boolean update(CauHinhTienDinhMucCa cauHinh) {
        String sql = "UPDATE CauHinhTienDinhMucCa SET soTienDinhMuc=?, ngayApDung=?, ngayKetThuc=?, trangThai=?, ghiChu=? WHERE maCauHinh=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, cauHinh.getSoTienDinhMuc());
            ps.setTimestamp(2, Timestamp.valueOf(cauHinh.getNgayApDung()));
            
            if (cauHinh.getNgayKetThuc() != null) ps.setTimestamp(3, Timestamp.valueOf(cauHinh.getNgayKetThuc()));
            else ps.setNull(3, java.sql.Types.TIMESTAMP);
            
            ps.setBoolean(4, cauHinh.isTrangThai());
            ps.setString(5, cauHinh.getGhiChu());
            ps.setString(6, cauHinh.getMaCauHinh());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    private CauHinhTienDinhMucCa mapRow(ResultSet rs) throws SQLException {
        CauHinhTienDinhMucCa ch = new CauHinhTienDinhMucCa();
        ch.setMaCauHinh(rs.getString("maCauHinh"));
        ch.setSoTienDinhMuc(rs.getDouble("soTienDinhMuc"));
        
        Timestamp np = rs.getTimestamp("ngayApDung");
        if(np != null) ch.setNgayApDung(np.toLocalDateTime());
        
        Timestamp nk = rs.getTimestamp("ngayKetThuc");
        if(nk != null) ch.setNgayKetThuc(nk.toLocalDateTime());
        
        ch.setTrangThai(rs.getBoolean("trangThai"));
        ch.setGhiChu(rs.getString("ghiChu"));
        return ch;
    }
}
