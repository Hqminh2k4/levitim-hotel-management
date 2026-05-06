package com.levitim.utils;

import com.levitim.exception.BusinessException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DBConnection {
    private static final Properties prop = new Properties();

    static {
        try (InputStream input = DBConnection.class.getClassLoader().getResourceAsStream("application.properties")) {
            if (input == null) {
                System.err.println("Cannot find application.properties");
            } else {
                prop.load(input);
                Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    public static Connection getConnection() throws BusinessException {
        try {
            String url = getConfig("DB_URL", "db.url");
            String username = getConfig("DB_USERNAME", "db.username");
            String password = getConfig("DB_PASSWORD", "db.password");
            if (isBlank(url) || isBlank(username)) {
                throw new BusinessException("Thiếu cấu hình kết nối DB. Hãy thiết lập DB_URL/DB_USERNAME hoặc db.url/db.username.");
            }
            return DriverManager.getConnection(
                url,
                username,
                password
            );
        } catch (SQLException e) {
            throw new BusinessException("Lỗi kết nối Cơ sở dữ liệu: " + e.getMessage());
        }
    }

    private static String getConfig(String envKey, String propertyKey) {
        String propertyValue = prop.getProperty(propertyKey);
        if (!isBlank(propertyValue)) {
            return propertyValue.trim();
        }
        String envValue = System.getenv(envKey);
        if (!isBlank(envValue)) {
            return envValue.trim();
        }
        return null;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
