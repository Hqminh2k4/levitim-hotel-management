package com.levitim.utils;

import com.levitim.entities.UserAccount;

/**
 * Holds the authenticated {@link UserAccount} for the current JVM session (desktop client).
 */
public final class SessionManager {

    private static final SessionManager INSTANCE = new SessionManager();

    private UserAccount currentUser;
    private String currentPassword;

    private SessionManager() {
    }

    public static SessionManager getInstance() {
        return INSTANCE;
    }

    public UserAccount getCurrentUser() {
        return currentUser;
    }

    public void setCurrentUser(UserAccount currentUser) {
        this.currentUser = currentUser;
    }

    public String getCurrentPassword() {
        return currentPassword;
    }

    public void setCurrentPassword(String currentPassword) {
        this.currentPassword = currentPassword;
    }

    public void logout() {
        this.currentUser = null;
        this.currentPassword = null;
    }
}
