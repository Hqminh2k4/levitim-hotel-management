package com.levitim.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;

public class DatabaseConnection {

    private static final String DB_URL  = EnvReader.get("db.url", "");
    private static final String DB_USER = EnvReader.get("db.username", "");
    private static final String DB_PASS = EnvReader.get("db.password", "");
    private static final HikariDataSource dataSource;

    static {
        if (DB_URL == null || DB_URL.isBlank() || DB_USER == null || DB_USER.isBlank()) {
            throw new RuntimeException("Missing DB config: db.url or db.username in .env");
        }
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(DB_URL);
        config.setUsername(DB_USER);
        config.setPassword(DB_PASS);

        int cores = Runtime.getRuntime().availableProcessors();
        config.setMinimumIdle(Math.max(2, Math.min(Math.max(1, cores - 1), 5)));
        config.setMaximumPoolSize(Math.max(5, Math.min(cores + 1, 15)));
        config.setConnectionTimeout(5000);
        config.setIdleTimeout(300000);
        config.setMaxLifetime(600000);
        config.setLeakDetectionThreshold(30000);
        config.addDataSourceProperty("sendStringParametersAsUnicode", "true");

        dataSource = new HikariDataSource(config);
    }

    public static Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    public static void closePool() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }
}
