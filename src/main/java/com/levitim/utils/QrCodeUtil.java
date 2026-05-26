package com.levitim.utils;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import javafx.scene.image.Image;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Sinh ảnh QR (PNG) cho JavaFX {@link ImageView}; dùng payload chuyển khoản tĩnh / VietQR-style.
 */
public final class QrCodeUtil {

    private QrCodeUtil() {
    }

    public static Image toFxImage(String text, int size) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return new Image(new ByteArrayInputStream(toPngBytes(text, size)));
        } catch (Exception ignored) {
            return null;
        }
    }

    public static byte[] toPngBytes(String text, int size) {
        if (text == null || text.isBlank()) {
            return new byte[0];
        }
        try {
            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix bitMatrix = writer.encode(text, BarcodeFormat.QR_CODE, size, size);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(bitMatrix, "PNG", out);
            return out.toByteArray();
        } catch (Exception ignored) {
            return new byte[0];
        }
    }

    /**
     * Tạo payload VietQR chuẩn EMV-Co để app ngân hàng quét chuyển khoản được.
     * Cấu trúc chính: 000201...6304{CRC16}.
     */
    public static String buildVietQrPayload(String bankBin,
                                            String accountNumber,
                                            BigDecimal amountVnd,
                                            String transferContent) {
        if (bankBin == null || bankBin.isBlank() || accountNumber == null || accountNumber.isBlank()) {
            return "";
        }
        String bin = bankBin.trim();
        String account = accountNumber.trim();
        String amount = amountVnd != null
                ? amountVnd.max(BigDecimal.ZERO).setScale(0, RoundingMode.DOWN).toPlainString()
                : "0";
        String content = sanitizeContent(transferContent);

        String providerInfo = tlv("00", bin) + tlv("01", account);
        String merchantAccount = tlv("00", "A000000727") + tlv("01", providerInfo) + tlv("02", "QRIBFTTA");
        String additional = tlv("08", content); // bill number/reference

        String body = tlv("00", "01")
                + tlv("01", "12")
                + tlv("38", merchantAccount)
                + tlv("53", "704")
                + tlv("54", amount)
                + tlv("58", "VN")
                + tlv("62", additional);

        String raw = body + "6304";
        String crc = crc16CcittFalse(raw);
        return raw + crc;
    }

    private static String sanitizeContent(String content) {
        if (content == null || content.isBlank()) {
            return "LEVITIM";
        }
        String s = content.trim().toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9 .,_\\-]", "");
        if (s.isBlank()) {
            s = "LEVITIM";
        }
        return s.length() > 25 ? s.substring(0, 25) : s;
    }

    private static String tlv(String tag, String value) {
        String v = value != null ? value : "";
        return tag + String.format("%02d", v.length()) + v;
    }

    private static String crc16CcittFalse(String input) {
        byte[] bytes = input.getBytes(StandardCharsets.UTF_8);
        int crc = 0xFFFF;
        for (byte b : bytes) {
            crc ^= (b & 0xFF) << 8;
            for (int i = 0; i < 8; i++) {
                if ((crc & 0x8000) != 0) {
                    crc = (crc << 1) ^ 0x1021;
                } else {
                    crc <<= 1;
                }
                crc &= 0xFFFF;
            }
        }
        return String.format("%04X", crc);
    }
}
