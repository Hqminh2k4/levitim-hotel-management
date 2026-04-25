package com.levitim.utils;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

public class ConfigUtils {
    private static final Properties prop = new Properties();

    static {
        try (InputStream input = ConfigUtils.class.getClassLoader().getResourceAsStream("application.properties")) {
            if (input != null) {
                // Read properties as UTF-8 so Vietnamese text is preserved.
                prop.load(new InputStreamReader(input, StandardCharsets.UTF_8));
            } else {
                System.err.println("Cannot find application.properties");
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    public static String getProperty(String key, String defaultValue) {
        return prop.getProperty(key, defaultValue);
    }

    public static String getProperty(String key) {
        return prop.getProperty(key);
    }
}
