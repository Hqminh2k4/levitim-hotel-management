package com.levitim.utils;

import com.levitim.entities.UserAccount;

/**
 * Holds the authenticated {@link UserAccount} for the current JVM session (desktop client).
 */
public final class SessionManager {

    private static final SessionManager INSTANCE = new SessionManager();

    private UserAccount currentUser;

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

    public void logout() {
        this.currentUser = null;
    }
}
