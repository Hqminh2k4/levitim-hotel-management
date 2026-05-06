package com.levitim.utils;

/**
 * Kiểm tra nội dung ô Excel từ file bên ngoài (chống chuỗi kích hoạt công thức / ký tự điều khiển).
 */
public final class ExcelCellGuards {

    private ExcelCellGuards() {
    }

    public static boolean hasFormulaInjectionPrefix(String s) {
        if (s == null) {
            return false;
        }
        String t = stripBom(s).stripLeading();
        if (t.isEmpty()) {
            return false;
        }
        char c = t.charAt(0);
        return c == '=' || c == '+' || c == '-' || c == '@' || c == '\t' || c == '\r';
    }

    public static boolean hasNullByte(String s) {
        return s != null && s.indexOf('\u0000') >= 0;
    }

    public static String trimToMax(String s, int max) {
        if (s == null) {
            return "";
        }
        String t = s.trim();
        return t.length() <= max ? t : t.substring(0, max);
    }

    private static String stripBom(String s) {
        if (s != null && !s.isEmpty() && s.charAt(0) == '\uFEFF') {
            return s.substring(1);
        }
        return s;
    }
}
