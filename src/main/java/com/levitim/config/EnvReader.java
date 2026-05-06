package com.levitim.config;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

public class EnvReader {
    private static final Map<String, String> envMap = new HashMap<>();

    static {
        // Prefer workspace .env (user edits), then fallback to classpath .env.
        if (!loadEnvFromWorkspace()) {
            loadEnvFromResources();
        }
    }

    private static boolean loadEnvFromWorkspace() {
        Path rootEnv = Paths.get(".env");
        if (!Files.exists(rootEnv)) {
            return false;
        }
        try (BufferedReader reader = Files.newBufferedReader(rootEnv, StandardCharsets.UTF_8)) {
            parseEnv(reader);
            return true;
        } catch (IOException e) {
            System.err.println("Warning: Could not load workspace .env. Falling back to classpath .env.");
            return false;
        }
    }

    private static void loadEnvFromResources() {
        try (InputStream inputStream = EnvReader.class.getClassLoader().getResourceAsStream(".env")) {
            if (inputStream == null) {
                System.err.println("Warning: .env not found (workspace/resources). Falling back to system env.");
                return;
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                parseEnv(reader);
            }
        } catch (IOException e) {
            System.err.println("Warning: Could not load .env from resources. Falling back to system env.");
            e.printStackTrace();
        }
    }

    private static void parseEnv(BufferedReader reader) throws IOException {
        String line;
        while ((line = reader.readLine()) != null) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }

            int equalsIndex = line.indexOf('=');
            if (equalsIndex <= 0) {
                continue;
            }

            String key = line.substring(0, equalsIndex).trim();
            String value = line.substring(equalsIndex + 1).trim();

            if ((value.startsWith("\"") && value.endsWith("\"")) || (value.startsWith("'") && value.endsWith("'"))) {
                if (value.length() >= 2) {
                    value = value.substring(1, value.length() - 1);
                }
            }

            envMap.put(key, value);
        }
    }

    public static String get(String key) {
        String value = envMap.get(key);
        return value != null ? value : System.getenv(key);
    }

    public static String get(String key, String defaultValue) {
        String value = get(key);
        return value != null ? value : defaultValue;
    }
}