package com.levitim.services.impl;

import com.levitim.config.EnvReader;
import com.levitim.services.ServiceException;
import vn.payos.PayOS;
import vn.payos.model.v2.paymentRequests.CreatePaymentLinkRequest;
import vn.payos.model.v2.paymentRequests.CreatePaymentLinkResponse;
import vn.payos.model.v2.paymentRequests.PaymentLink;
import vn.payos.model.v2.paymentRequests.PaymentLinkItem;
import vn.payos.model.v2.paymentRequests.PaymentLinkStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.concurrent.ThreadLocalRandom;

public class PayOsPaymentService {

    private final PayOS client;

    public PayOsPaymentService() {
        String clientId = EnvReader.get("payos.client.id", "");
        String apiKey = EnvReader.get("payos.api.key", "");
        String checksumKey = EnvReader.get("payos.checksum.key", "");
        if (clientId.isBlank() || apiKey.isBlank() || checksumKey.isBlank()) {
            client = null;
        } else {
            client = new PayOS(clientId.trim(), apiKey.trim(), checksumKey.trim());
        }
    }

    public PaymentSession createPayment(String reference, BigDecimal amount, String itemName) {
        ensureConfigured();
        long wholeAmount = toWholeVnd(amount);
        if (wholeAmount <= 0) {
            throw new ServiceException("Số tiền thanh toán PayOS phải lớn hơn 0.");
        }
        long orderCode = nextOrderCode();
        String description = compactDescription(reference);
        PaymentLinkItem item = PaymentLinkItem.builder()
                .name(compactItemName(itemName))
                .quantity(1)
                .price(wholeAmount)
                .build();
        CreatePaymentLinkRequest request = CreatePaymentLinkRequest.builder()
                .orderCode(orderCode)
                .amount(wholeAmount)
                .description(description)
                .returnUrl(EnvReader.get("payos.return.url", "https://payos.vn"))
                .cancelUrl(EnvReader.get("payos.cancel.url", "https://payos.vn"))
                .item(item)
                .build();
        try {
            CreatePaymentLinkResponse response = client.paymentRequests().create(request);
            return new PaymentSession(
                    response.getOrderCode(),
                    response.getPaymentLinkId(),
                    response.getQrCode(),
                    response.getStatus()
            );
        } catch (RuntimeException ex) {
            throw new ServiceException("Không tạo được thanh toán PayOS: " + ex.getMessage());
        }
    }

    public PaymentLinkStatus getStatus(Long orderCode) {
        ensureConfigured();
        if (orderCode == null) {
            throw new ServiceException("Thiếu orderCode PayOS.");
        }
        try {
            PaymentLink link = client.paymentRequests().get(orderCode);
            return link.getStatus();
        } catch (RuntimeException ex) {
            throw new ServiceException("Không đọc được trạng thái PayOS: " + ex.getMessage());
        }
    }

    public void cancelPayment(PaymentSession session, String reason) {
        if (session == null || session.orderCode() == null) {
            return;
        }
        ensureConfigured();
        try {
            if (session.paymentLinkId() != null && !session.paymentLinkId().isBlank()) {
                client.paymentRequests().cancel(session.paymentLinkId(), reason != null && !reason.isBlank() ? reason : "Hủy bởi LeViTiM");
            } else {
                client.paymentRequests().cancel(session.orderCode(), reason != null && !reason.isBlank() ? reason : "Hủy bởi LeViTiM");
            }
        } catch (RuntimeException ex) {
            throw new ServiceException("Không hủy được thanh toán PayOS: " + ex.getMessage());
        }
    }

    private void ensureConfigured() {
        if (client == null) {
            throw new ServiceException("Chưa cấu hình payos.client.id / payos.api.key / payos.checksum.key trong .env.");
        }
    }

    private static long toWholeVnd(BigDecimal amount) {
        return (amount == null ? BigDecimal.ZERO : amount)
                .setScale(0, RoundingMode.HALF_UP)
                .longValue();
    }

    private static long nextOrderCode() {
        long seconds = Instant.now().getEpochSecond();
        long suffix = ThreadLocalRandom.current().nextLong(100, 999);
        return seconds * 1000 + suffix;
    }

    private static String compactDescription(String value) {
        String s = value == null || value.isBlank() ? "LEVITIM" : value.trim().toUpperCase();
        s = s.replaceAll("[^A-Z0-9 ]", " ").replaceAll("\\s+", " ").trim();
        return s.length() > 25 ? s.substring(0, 25).trim() : s;
    }

    private static String compactItemName(String value) {
        String s = value == null || value.isBlank() ? "Thanh toan LeViTiM" : value.trim();
        return s.length() > 100 ? s.substring(0, 100) : s;
    }

    public record PaymentSession(Long orderCode, String paymentLinkId, String qrCode, PaymentLinkStatus status) {
    }
}
