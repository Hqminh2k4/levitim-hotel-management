package com.levitim.services.impl;

import com.levitim.config.EnvReader;
import com.levitim.utils.QrCodeUtil;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Enumeration;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Logger;

public final class CustomerDisplayServer {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final CustomerDisplayServer INSTANCE = new CustomerDisplayServer();
    private static final Logger LOG = Logger.getLogger(CustomerDisplayServer.class.getName());

    private final NumberFormat vndFormat = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"));
    private final AtomicLong version = new AtomicLong(1);
    private volatile HttpServer server;
    private volatile DisplayState state = DisplayState.idle(1);
    private volatile int port = 8088;

    private CustomerDisplayServer() {
        vndFormat.setMaximumFractionDigits(0);
        vndFormat.setMinimumFractionDigits(0);
    }

    public static CustomerDisplayServer getInstance() {
        return INSTANCE;
    }

    public synchronized void start() {
        if (server != null) {
            return;
        }
        port = parsePort(EnvReader.get("customer.display.port", "8088"));
        try {
            HttpServer http = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
            http.createContext("/", this::handleIndex);
            http.createContext("/customer-display", this::handleIndex);
            http.createContext("/api/state", this::handleState);
            http.createContext("/api/qr", this::handleQr);
            http.setExecutor(Executors.newCachedThreadPool(r -> {
                Thread t = new Thread(r, "levitim-customer-display");
                t.setDaemon(true);
                return t;
            }));
            http.start();
            server = http;
            showIdle();
            LOG.info(() -> "[CustomerDisplay] Listening at " + localUrl());
        } catch (IOException ex) {
            System.err.println("[CustomerDisplay] Could not start on port " + port + ": " + ex.getMessage());
        }
    }

    public synchronized void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
    }

    public String localUrl() {
        return "http://" + resolveLanAddress() + ":" + port + "/customer-display";
    }

    public void showIdle() {
        state = DisplayState.idle(version.incrementAndGet());
    }

    public void showPayment(String title,
                            String subtitle,
                            BigDecimal amount,
                            String reference,
                            String qrPayload) {
        if (qrPayload == null || qrPayload.isBlank()) {
            return;
        }
        String amountText = amount != null ? vndFormat.format(amount.max(BigDecimal.ZERO)) + "đ" : "0đ";
        state = new DisplayState(
                version.incrementAndGet(),
                "PAYMENT",
                safe(title, "Thanh toán"),
                safe(subtitle, "Quét QR để thanh toán"),
                amountText,
                safe(reference, ""),
                qrPayload,
                "Đang chờ thanh toán",
                LocalDateTime.now().format(TIME_FMT));
    }

    public void showSuccess(String title, BigDecimal amount, String reference) {
        String amountText = amount != null ? vndFormat.format(amount.max(BigDecimal.ZERO)) + "đ" : "";
        long successVersion = version.incrementAndGet();
        state = new DisplayState(
                successVersion,
                "SUCCESS",
                safe(title, "Thanh toán thành công"),
                "Cảm ơn quý khách",
                amountText,
                safe(reference, ""),
                "",
                "Đã nhận thanh toán",
                LocalDateTime.now().format(TIME_FMT));
        Thread reset = new Thread(() -> {
            try {
                Thread.sleep(4500);
                if (state.version() == successVersion && "SUCCESS".equals(state.mode())) {
                    showIdle();
                }
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }, "levitim-customer-display-success-reset");
        reset.setDaemon(true);
        reset.start();
    }

    private void handleIndex(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            send(exchange, 405, "text/plain; charset=utf-8", "Method Not Allowed".getBytes(StandardCharsets.UTF_8));
            return;
        }
        send(exchange, 200, "text/html; charset=utf-8", indexHtml().getBytes(StandardCharsets.UTF_8));
    }

    private void handleState(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            send(exchange, 405, "text/plain; charset=utf-8", "Method Not Allowed".getBytes(StandardCharsets.UTF_8));
            return;
        }
        sendNoCache(exchange, 200, "application/json; charset=utf-8", state.toJson().getBytes(StandardCharsets.UTF_8));
    }

    private void handleQr(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            send(exchange, 405, "text/plain; charset=utf-8", "Method Not Allowed".getBytes(StandardCharsets.UTF_8));
            return;
        }
        DisplayState current = state;
        byte[] png = "PAYMENT".equals(current.mode()) ? QrCodeUtil.toPngBytes(current.qrPayload(), 720) : new byte[0];
        if (png.length == 0) {
            sendNoCache(exchange, 204, "image/png", png);
            return;
        }
        sendNoCache(exchange, 200, "image/png", png);
    }

    private void sendNoCache(HttpExchange exchange, int status, String contentType, byte[] body) throws IOException {
        Headers headers = exchange.getResponseHeaders();
        headers.set("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
        headers.set("Pragma", "no-cache");
        send(exchange, status, contentType, body);
    }

    private void send(HttpExchange exchange, int status, String contentType, byte[] body) throws IOException {
        byte[] out = body != null ? body : new byte[0];
        Headers headers = exchange.getResponseHeaders();
        headers.set("Content-Type", contentType);
        headers.set("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(status, out.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(out);
        }
    }

    private static int parsePort(String value) {
        try {
            int p = Integer.parseInt(value != null ? value.trim() : "");
            return p > 0 && p < 65536 ? p : 8088;
        } catch (NumberFormatException ex) {
            return 8088;
        }
    }

    private static String resolveLanAddress() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) {
                    continue;
                }
                Enumeration<InetAddress> addresses = ni.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress address = addresses.nextElement();
                    String host = address.getHostAddress();
                    if (host != null && host.matches("\\d+\\.\\d+\\.\\d+\\.\\d+") && !host.startsWith("127.")) {
                        return host;
                    }
                }
            }
            return InetAddress.getLocalHost().getHostAddress();
        } catch (Exception ex) {
            return "127.0.0.1";
        }
    }

    private static String safe(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private static String esc(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(value.length() + 16);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 32) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }

    private String indexHtml() {
        return """
                <!doctype html>
                <html lang="vi">
                <head>
                  <meta charset="utf-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1">
                  <title>LeViTiM Customer Display</title>
                  <style>
                    * { box-sizing: border-box; }
                    body { margin: 0; min-height: 100vh; font-family: Arial, sans-serif; background: #07111f; color: #f8fafc; display: grid; place-items: center; }
                    main { width: min(92vw, 560px); text-align: center; padding: 28px 18px; }
                    .brand { font-size: 42px; font-weight: 900; letter-spacing: 1px; color: #60a5fa; margin-bottom: 10px; }
                    .tag { color: #cbd5e1; font-size: 16px; margin-bottom: 28px; }
                    .panel { background: #ffffff; color: #0f172a; border-radius: 18px; padding: 22px; box-shadow: 0 24px 80px rgba(0,0,0,.35); }
                    .title { font-size: 24px; font-weight: 900; margin: 4px 0 8px; }
                    .sub { color: #64748b; font-weight: 700; margin-bottom: 14px; }
                    .amount { font-size: 42px; font-weight: 900; color: #2563eb; margin: 8px 0 16px; }
                    .qr { width: min(72vw, 360px); aspect-ratio: 1 / 1; object-fit: contain; border: 10px solid #f8fafc; border-radius: 18px; background: white; }
                    .ref { color: #475569; font-size: 14px; font-weight: 800; margin-top: 14px; overflow-wrap: anywhere; }
                    .status { display: inline-block; margin-top: 16px; padding: 8px 14px; border-radius: 999px; background: #fef3c7; color: #92400e; font-weight: 900; }
                    .success .status { background: #dcfce7; color: #166534; }
                    .success-mark { font-size: 92px; line-height: 1; color: #16a34a; margin: 16px 0; }
                    .idle-card { border: 1px solid rgba(148,163,184,.24); border-radius: 18px; padding: 34px 20px; background: rgba(15,23,42,.7); }
                    .clock { margin-top: 18px; color: #94a3b8; font-size: 13px; }
                  </style>
                </head>
                <body>
                  <main id="app">
                    <section class="idle-card">
                      <div class="brand">LeViTiM Hotel</div>
                      <div class="tag">Màn hình thanh toán dành cho khách hàng</div>
                      <div class="clock" id="clock"></div>
                    </section>
                  </main>
                  <script>
                    let lastVersion = -1;
                    const app = document.getElementById('app');
                    function escapeHtml(s) {
                      return String(s || '').replace(/[&<>"']/g, m => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#039;'}[m]));
                    }
                    function renderIdle() {
                      app.className = '';
                      app.innerHTML = `<section class="idle-card"><div class="brand">LeViTiM Hotel</div><div class="tag">Màn hình thanh toán dành cho khách hàng</div><div class="clock" id="clock"></div></section>`;
                    }
                    function renderPayment(s) {
                      app.className = '';
                      app.innerHTML = `<section class="panel"><div class="title">${escapeHtml(s.title)}</div><div class="sub">${escapeHtml(s.subtitle)}</div><div class="amount">${escapeHtml(s.amount)}</div><img class="qr" src="/api/qr?v=${s.version}" alt="QR thanh toán"><div class="ref">${escapeHtml(s.reference)}</div><div class="status">${escapeHtml(s.status)}</div></section>`;
                    }
                    function renderSuccess(s) {
                      app.className = 'success';
                      app.innerHTML = `<section class="panel"><div class="title">${escapeHtml(s.title)}</div><div class="success-mark">✓</div><div class="amount">${escapeHtml(s.amount)}</div><div class="ref">${escapeHtml(s.reference)}</div><div class="status">${escapeHtml(s.status)}</div></section>`;
                    }
                    async function poll() {
                      try {
                        const res = await fetch('/api/state', { cache: 'no-store' });
                        const s = await res.json();
                        if (s.version !== lastVersion) {
                          lastVersion = s.version;
                          if (s.mode === 'PAYMENT') renderPayment(s);
                          else if (s.mode === 'SUCCESS') renderSuccess(s);
                          else renderIdle();
                        }
                        const clock = document.getElementById('clock');
                        if (clock) clock.textContent = new Date().toLocaleString('vi-VN');
                      } catch (e) {}
                    }
                    poll();
                    setInterval(poll, 700);
                  </script>
                </body>
                </html>
                """;
    }

    private record DisplayState(long version,
                                String mode,
                                String title,
                                String subtitle,
                                String amount,
                                String reference,
                                String qrPayload,
                                String status,
                                String updatedAt) {
        static DisplayState idle(long version) {
            return new DisplayState(version, "IDLE", "LeViTiM Hotel", "Màn hình chờ", "", "", "", "Sẵn sàng", LocalDateTime.now().format(TIME_FMT));
        }

        String toJson() {
            return "{"
                    + "\"version\":" + version
                    + ",\"mode\":\"" + esc(mode) + "\""
                    + ",\"title\":\"" + esc(title) + "\""
                    + ",\"subtitle\":\"" + esc(subtitle) + "\""
                    + ",\"amount\":\"" + esc(amount) + "\""
                    + ",\"reference\":\"" + esc(reference) + "\""
                    + ",\"status\":\"" + esc(status) + "\""
                    + ",\"updatedAt\":\"" + esc(updatedAt) + "\""
                    + "}";
        }
    }
}
