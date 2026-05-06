package com.levitim.utils;

import java.sql.SQLException;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Chuyển lỗi JDBC/SQL Server thành thông điệp ngắn, dễ hiểu cho người dùng không chuyên IT.
 */
public final class JdbcFriendlyMessages {

    private static final Pattern DUPLICATE_VALUE = Pattern.compile(
            "(?i)duplicate\\s+key\\s+value\\s+is\\s*\\(([^)]+)\\)"
    );

    private JdbcFriendlyMessages() {
    }

    public static String forGuestSave(SQLException e) {
        if (e == null) {
            return "Không lưu được dữ liệu. Vui lòng thử lại sau.";
        }
        String msg = e.getMessage();
        String m = msg == null ? "" : msg.toLowerCase(Locale.ROOT);
        if (m.contains("unique")
                || m.contains("duplicate")
                || "23000".equals(e.getSQLState())) {
            String snippet = extractDuplicateValue(msg);
            if (snippet != null && !snippet.isBlank()) {
                String safe = sanitizeSnippet(snippet, 24);
                return "Số CCCD/hộ chiếu hoặc số điện thoại «" + safe + "» đã có trong hệ thống (trùng với khách đã lưu). "
                        + "Hãy sửa dòng tương ứng trong Excel hoặc cập nhật khách hiện có.";
            }
            return "Số CCCD/hộ chiếu hoặc số điện thoại đã tồn tại trên hệ thống (trùng với khách đã lưu).";
        }
        return "Không lưu được dữ liệu. Vui lòng thử lại sau hoặc liên hệ bộ phận hỗ trợ.";
    }

    private static String extractDuplicateValue(String msg) {
        if (msg == null) {
            return null;
        }
        Matcher mat = DUPLICATE_VALUE.matcher(msg);
        if (mat.find()) {
            return mat.group(1).trim();
        }
        return null;
    }

    /** Chỉ giữ ký tự an toàn để hiển thị (tránh chuỗi quá dài / ký tự lạ). */
    private static String sanitizeSnippet(String raw, int maxLen) {
        if (raw == null || raw.isBlank()) {
            return "…";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < raw.length() && sb.length() < maxLen; i++) {
            char c = raw.charAt(i);
            boolean ok = (c >= '0' && c <= '9')
                    || (c >= 'A' && c <= 'Z')
                    || (c >= 'a' && c <= 'z')
                    || c == ' ' || c == '+' || c == '-' || c == '.' || c == '/';
            if (ok) {
                sb.append(c);
            }
        }
        String s = sb.toString().trim();
        return s.isEmpty() ? "…" : s;
    }
}
