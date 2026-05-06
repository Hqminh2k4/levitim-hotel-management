package com.levitim.dao.impl;

import com.levitim.dao.ChiTietCaLamDao;
import com.levitim.entity.ChiTietCaLam;
import com.levitim.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.sql.Types;

public class ChiTietCaLamDaoImpl implements ChiTietCaLamDao {

    @Override
    public List<ChiTietCaLam> findByMaNhanVien(String maNhanVien) {
        List<ChiTietCaLam> list = new ArrayList<>();
        String sql = "SELECT * FROM ChiTietCaLam WHERE nhanVien = ? ORDER BY ngayLam DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maNhanVien);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public ChiTietCaLam findCurrentShift(String maNhanVien) {
        String sql = "SELECT TOP 1 * FROM ChiTietCaLam WHERE nhanVien = ? AND thoiGianKetCaThucTe IS NULL ORDER BY thoiGianMoCaThucTe DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maNhanVien);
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
    public ChiTietCaLam findById(String maChiTietCaLam) {
        String sql = "SELECT * FROM ChiTietCaLam WHERE maChiTietCaLam = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maChiTietCaLam);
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
    public boolean create(ChiTietCaLam ctcl) {
        String sql = "INSERT INTO ChiTietCaLam (maChiTietCaLam, caLam, nhanVien, ngayLam, maCauHinhTienDinhMucCa, thoiGianMoCaThucTe, " +
                "thoiGianKetCaThucTe, soTienMoCa, soTienMoCaThucTe, soTienThuTienMat, soTienThuChuyenKhoan, soTienChiTienMat, " +
                "soTienChiChuyenKhoan, soTienNopKet, soTienQuy, tienDoanhThuCa, soTienChenhLech, ghiChu) VALUES " +
                "(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setString(1, ctcl.getMaChiTietCaLam());
            ps.setString(2, ctcl.getCaLam());
            ps.setString(3, ctcl.getNhanVien());
            ps.setTimestamp(4, java.sql.Timestamp.valueOf(ctcl.getNgayLam()));
            
            if (ctcl.getMaCauHinhTienDinhMucCa() != null) ps.setString(5, ctcl.getMaCauHinhTienDinhMucCa());
            else ps.setNull(5, Types.VARCHAR);

            if (ctcl.getThoiGianMoCaThucTe() != null) ps.setTimestamp(6, java.sql.Timestamp.valueOf(ctcl.getThoiGianMoCaThucTe()));
            else ps.setNull(6, Types.TIMESTAMP);

            if (ctcl.getThoiGianKetCaThucTe() != null) ps.setTimestamp(7, java.sql.Timestamp.valueOf(ctcl.getThoiGianKetCaThucTe()));
            else ps.setNull(7, Types.TIMESTAMP);

            ps.setDouble(8, ctcl.getSoTienMoCa());

            if (ctcl.getSoTienMoCaThucTe() != null) ps.setDouble(9, ctcl.getSoTienMoCaThucTe());
            else ps.setNull(9, Types.DECIMAL);

            ps.setDouble(10, ctcl.getSoTienThuTienMat());
            ps.setDouble(11, ctcl.getSoTienThuChuyenKhoan());
            ps.setDouble(12, ctcl.getSoTienChiTienMat());
            ps.setDouble(13, ctcl.getSoTienChiChuyenKhoan());
            ps.setDouble(14, ctcl.getSoTienNopKet());
            ps.setDouble(15, ctcl.getSoTienQuy());
            ps.setDouble(16, ctcl.getTienDoanhThuCa());
            ps.setDouble(17, ctcl.getSoTienChenhLech());
            ps.setString(18, ctcl.getGhiChu());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public boolean update(ChiTietCaLam ctcl) {
        String sql = "UPDATE ChiTietCaLam SET caLam=?, nhanVien=?, ngayLam=?, maCauHinhTienDinhMucCa=?, thoiGianMoCaThucTe=?, " +
                "thoiGianKetCaThucTe=?, soTienMoCa=?, soTienMoCaThucTe=?, soTienThuTienMat=?, soTienThuChuyenKhoan=?, soTienChiTienMat=?, " +
                "soTienChiChuyenKhoan=?, soTienNopKet=?, soTienQuy=?, tienDoanhThuCa=?, soTienChenhLech=?, ghiChu=? " +
                "WHERE maChiTietCaLam=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setString(1, ctcl.getCaLam());
            ps.setString(2, ctcl.getNhanVien());
            ps.setTimestamp(3, java.sql.Timestamp.valueOf(ctcl.getNgayLam()));
            
            if (ctcl.getMaCauHinhTienDinhMucCa() != null) ps.setString(4, ctcl.getMaCauHinhTienDinhMucCa());
            else ps.setNull(4, Types.VARCHAR);

            if (ctcl.getThoiGianMoCaThucTe() != null) ps.setTimestamp(5, java.sql.Timestamp.valueOf(ctcl.getThoiGianMoCaThucTe()));
            else ps.setNull(5, Types.TIMESTAMP);

            if (ctcl.getThoiGianKetCaThucTe() != null) ps.setTimestamp(6, java.sql.Timestamp.valueOf(ctcl.getThoiGianKetCaThucTe()));
            else ps.setNull(6, Types.TIMESTAMP);

            ps.setDouble(7, ctcl.getSoTienMoCa());

            if (ctcl.getSoTienMoCaThucTe() != null) ps.setDouble(8, ctcl.getSoTienMoCaThucTe());
            else ps.setNull(8, Types.DECIMAL);

            ps.setDouble(9, ctcl.getSoTienThuTienMat());
            ps.setDouble(10, ctcl.getSoTienThuChuyenKhoan());
            ps.setDouble(11, ctcl.getSoTienChiTienMat());
            ps.setDouble(12, ctcl.getSoTienChiChuyenKhoan());
            ps.setDouble(13, ctcl.getSoTienNopKet());
            ps.setDouble(14, ctcl.getSoTienQuy());
            ps.setDouble(15, ctcl.getTienDoanhThuCa());
            ps.setDouble(16, ctcl.getSoTienChenhLech());
            ps.setString(17, ctcl.getGhiChu());
            
            ps.setString(18, ctcl.getMaChiTietCaLam());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public double calculateTotalRevenue(String maChiTietCaLam) {
        String sql = "SELECT ISNULL(SUM(tongTien), 0) FROM HoaDon WHERE maChiTietCaLam = ? AND phuongThucThanhToan = N'TienMat'";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maChiTietCaLam);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getDouble(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0.0;
    }

    @Override
    public double getPreviousShiftBalance() {
        String sql = "SELECT TOP 1 soTienQuy FROM ChiTietCaLam WHERE thoiGianKetCaThucTe IS NOT NULL ORDER BY ngayLam DESC, thoiGianKetCaThucTe DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getDouble(1);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0.0;
    }

    private ChiTietCaLam mapRow(ResultSet rs) throws SQLException {
        ChiTietCaLam ctcl = new ChiTietCaLam();
        ctcl.setMaChiTietCaLam(rs.getString("maChiTietCaLam"));
        ctcl.setCaLam(rs.getString("caLam"));
        ctcl.setNhanVien(rs.getString("nhanVien"));
        
        java.sql.Timestamp nl = rs.getTimestamp("ngayLam");
        if (nl != null) ctcl.setNgayLam(nl.toLocalDateTime());
        
        ctcl.setMaCauHinhTienDinhMucCa(rs.getString("maCauHinhTienDinhMucCa"));
        
        java.sql.Timestamp moCa = rs.getTimestamp("thoiGianMoCaThucTe");
        if (moCa != null) ctcl.setThoiGianMoCaThucTe(moCa.toLocalDateTime());
        
        java.sql.Timestamp ketCa = rs.getTimestamp("thoiGianKetCaThucTe");
        if (ketCa != null) ctcl.setThoiGianKetCaThucTe(ketCa.toLocalDateTime());
        
        ctcl.setSoTienMoCa(rs.getDouble("soTienMoCa"));
        
        double moCaThucTe = rs.getDouble("soTienMoCaThucTe");
        if (!rs.wasNull()) ctcl.setSoTienMoCaThucTe(moCaThucTe);
        else ctcl.setSoTienMoCaThucTe(null);

        ctcl.setSoTienThuTienMat(rs.getDouble("soTienThuTienMat"));
        ctcl.setSoTienThuChuyenKhoan(rs.getDouble("soTienThuChuyenKhoan"));
        ctcl.setSoTienChiTienMat(rs.getDouble("soTienChiTienMat"));
        ctcl.setSoTienChiChuyenKhoan(rs.getDouble("soTienChiChuyenKhoan"));
        ctcl.setSoTienNopKet(rs.getDouble("soTienNopKet"));
        ctcl.setSoTienQuy(rs.getDouble("soTienQuy"));
        ctcl.setTienDoanhThuCa(rs.getDouble("tienDoanhThuCa"));
        ctcl.setSoTienChenhLech(rs.getDouble("soTienChenhLech"));
        ctcl.setGhiChu(rs.getString("ghiChu"));
        
        return ctcl;
    }
}
