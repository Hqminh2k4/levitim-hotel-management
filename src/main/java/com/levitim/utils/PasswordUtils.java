package com.levitim.utils;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Password hashing and verification compatible with BCrypt hashes and legacy plain-text seed data.
 */
public final class PasswordUtils {

    private PasswordUtils() {
    }

    public static String hashPassword(String plainTextPassword) {
        return BCrypt.hashpw(plainTextPassword, BCrypt.gensalt(12));
    }

    public static boolean checkPassword(String plainTextPassword, String storedPassword) {
        if (storedPassword == null || plainTextPassword == null) {
            return false;
        }

        if (isBcryptHash(storedPassword)) {
            try {
                return BCrypt.checkpw(plainTextPassword, normalizeBcryptRevision(storedPassword));
            } catch (Exception e) {
                return false;
            }
        }

        return plainTextPassword.equals(storedPassword);
    }

    public static boolean isBcryptHash(String storedPassword) {
        return storedPassword != null
                && (storedPassword.startsWith("$2a$")
                || storedPassword.startsWith("$2b$")
                || storedPassword.startsWith("$2y$"));
    }

    private static String normalizeBcryptRevision(String hash) {
        if (hash.startsWith("$2b$") || hash.startsWith("$2y$")) {
            return "$2a$" + hash.substring(4);
        }
        return hash;
    }
}
