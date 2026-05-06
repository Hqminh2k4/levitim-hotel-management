package com.levitim.service;

import com.levitim.config.AppDependencies;
import com.levitim.dao.TaiKhoanDao;
import com.levitim.entity.TaiKhoan;
import com.levitim.exception.BusinessException;

public class XacThucService {
    private TaiKhoanDao taiKhoanDAO;

    public XacThucService() {
        this(AppDependencies.taiKhoanDao());
    }

    public XacThucService(TaiKhoanDao taiKhoanDAO) {
        this.taiKhoanDAO = taiKhoanDAO;
    }

    public TaiKhoan authenticate(String username, String password) throws BusinessException {
        if (username == null || username.trim().isEmpty()) {
            throw new BusinessException("Vui lòng nhập tên đăng nhập!");
        }
        if (password == null || password.trim().isEmpty()) {
            throw new BusinessException("Vui lòng nhập mật khẩu!");
        }

        TaiKhoan tk = taiKhoanDAO.findByTenDangNhap(username);
        
        if (tk == null) {
            throw new BusinessException("Tài khoản không tồn tại!");
        }
        
        if (!tk.isTrangThai()) {
            throw new BusinessException("Tài khoản đã bị khóa, vui lòng liên hệ Quản lý!");
        }
        
        if (!com.levitim.utils.PasswordUtils.checkPassword(password, tk.getMatKhau())) {
            throw new BusinessException("Mật khẩu không chính xác!");
        }
        
        return tk;
    }
}
