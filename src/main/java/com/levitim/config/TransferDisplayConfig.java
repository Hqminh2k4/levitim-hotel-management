package com.levitim.config;

import java.util.Map;

/**
 * Thông tin hiển thị chuyển khoản / QR — đọc từ .env (payment.transfer.* và fallback qr.*).
 */
public final class TransferDisplayConfig {

    private TransferDisplayConfig() {
    }

    public static String bankDisplayName() {
        return EnvReader.get(
                "payment.transfer.bank.display",
                EnvReader.get("payment.transfer.bank.name", EnvReader.get("qr.bank.code", "—"))
        );
    }

    public static String accountNumber() {
        return EnvReader.get(
                "payment.transfer.account.number",
                EnvReader.get("qr.account.number", "—")
        );
    }

    public static String accountHolder() {
        return EnvReader.get(
                "payment.transfer.account.name",
                EnvReader.get("qr.account.name", "—")
        );
    }

    /**
     * Mã BIN/NAPAS ngân hàng để tạo payload VietQR (EMV-Co).
     * Có thể cấu hình trực tiếp bằng {@code payment.transfer.bank.bin} hoặc {@code qr.bank.bin}.
     */
    public static String bankBin() {
        String configured = EnvReader.get("payment.transfer.bank.bin", EnvReader.get("qr.bank.bin", "")).trim();
        if (!configured.isBlank()) {
            return configured;
        }
        String code = bankDisplayName().trim().toUpperCase();
        return BANK_BIN_BY_CODE.getOrDefault(code, "");
    }

    private static final Map<String, String> BANK_BIN_BY_CODE = Map.ofEntries(
            Map.entry("MB", "970422"),
            Map.entry("MBBANK", "970422"),
            Map.entry("VCB", "970436"),
            Map.entry("VIETCOMBANK", "970436"),
            Map.entry("BIDV", "970418"),
            Map.entry("CTG", "970415"),
            Map.entry("VIETINBANK", "970415"),
            Map.entry("ACB", "970416"),
            Map.entry("TCB", "970407"),
            Map.entry("TECHCOMBANK", "970407"),
            Map.entry("VPB", "970432"),
            Map.entry("VPBANK", "970432")
    );
}
