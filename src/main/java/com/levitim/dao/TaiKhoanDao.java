package com.levitim.dao;

import com.levitim.entity.TaiKhoan;

public interface TaiKhoanDao {
    TaiKhoan findByTenDangNhap(String tenDangNhap);
    
    // Tìm kiếm thuần bằng Email của nhân viên
    TaiKhoan findByEmail(String email);
    
    // Cập nhật mật khẩu mới
    boolean updatePassword(String tenDangNhap, String newPassword);
}
