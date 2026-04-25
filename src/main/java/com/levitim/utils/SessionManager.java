package com.levitim.utils;

import com.levitim.entity.TaiKhoan;

public class SessionManager {
    private static SessionManager instance;
    private TaiKhoan currentUser;

    private SessionManager() {
    }

    public static SessionManager getInstance() {
        if (instance == null) {
            instance = new SessionManager();
        }
        return instance;
    }

    public TaiKhoan getCurrentUser() {
        return currentUser;
    }

    public void setCurrentUser(TaiKhoan currentUser) {
        this.currentUser = currentUser;
    }

    public void logout() {
        this.currentUser = null;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public boolean isManager() {
        return currentUser != null && "QuanLy".equalsIgnoreCase(currentUser.getVaiTro());
    }
}
