package com.levitim.utils;

import com.levitim.entities.UserAccount;

public final class AdminUiGuard {

    private AdminUiGuard() {
    }

    public static boolean isAdmin() {
        UserAccount u = SessionManager.getInstance().getCurrentUser();
        return u != null && u.getRoleName() != null && "ADMIN".equalsIgnoreCase(u.getRoleName().trim());
    }
}
