package com.levitim.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    private static final String DB_URL  = EnvReader.get("db.url", "");
    private static final String DB_USER = EnvReader.get("db.username", "");
    private static final String DB_PASS = EnvReader.get("db.password", "");

    public static Connection getConnection() throws SQLException {
        if (DB_URL == null || DB_URL.isBlank() || DB_USER == null || DB_USER.isBlank()) {
            throw new SQLException("Missing DB config: db.url or db.username in .env");
        }
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
    }
}