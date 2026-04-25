package com.levitim.dao.impl;

import com.levitim.dao.TaiKhoanDao;
import com.levitim.entity.TaiKhoan;
import com.levitim.exception.BusinessException;
import com.levitim.utils.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class TaiKhoanDaoImpl implements TaiKhoanDao {
    
    @Override
    public TaiKhoan findByTenDangNhap(String tenDangNhap) {
        String sql = "SELECT * FROM TaiKhoan WHERE tenDangNhap = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setString(1, tenDangNhap);
            
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    TaiKhoan tk = new TaiKhoan();
                    tk.setMaTaiKhoan(rs.getString("maTaiKhoan"));
                    tk.setMaNhanVien(rs.getString("maNhanVien"));
                    tk.setVaiTro(rs.getString("vaiTro"));
                    tk.setTenDangNhap(rs.getString("tenDangNhap"));
                    tk.setMatKhau(rs.getString("matKhau"));
                    tk.setTrangThai(rs.getBoolean("trangThai"));
                    return tk;
                }
            }
        } catch (BusinessException | SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public TaiKhoan findByEmail(String email) {
        // Chỉ cho phép tìm dựa trên cột email ở bảng NhanVien
        String sql = "SELECT tk.* FROM TaiKhoan tk LEFT JOIN NhanVien nv ON tk.maNhanVien = nv.maNhanVien " +
                     "WHERE nv.email = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    TaiKhoan tk = new TaiKhoan();
                    tk.setMaTaiKhoan(rs.getString("maTaiKhoan"));
                    tk.setMaNhanVien(rs.getString("maNhanVien"));
                    tk.setVaiTro(rs.getString("vaiTro"));
                    tk.setTenDangNhap(rs.getString("tenDangNhap"));
                    tk.setMatKhau(rs.getString("matKhau"));
                    tk.setTrangThai(rs.getBoolean("trangThai"));
                    return tk;
                }
            }
        } catch (SQLException e) {
            throw new BusinessException("Lỗi truy vấn tài khoản: " + e.getMessage());
        }
        return null;
    }

    @Override
    public boolean updatePassword(String tenDangNhap, String newPassword) {
        String sql = "UPDATE TaiKhoan SET matKhau = ? WHERE tenDangNhap = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setString(1, com.levitim.utils.PasswordUtils.hashPassword(newPassword));
            ps.setString(2, tenDangNhap);
            
            return ps.executeUpdate() > 0;
            
        } catch (SQLException e) {
            throw new BusinessException("Lỗi cập nhật mật khẩu: " + e.getMessage());
        }
    }
}
