package com.levitim.services.impl;

import com.levitim.config.EnvReader;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.awt.Toolkit;
import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Logger;

public final class LocalNotificationServer {

    public record Notification(long id, String type, String title, String message, String createdAt, boolean read) {
    }

    public record ChatMessage(long id, String sender, String recipient, String conversationId, String message,
                              String createdAt, boolean mine, boolean group) {
    }

    public record ChatConversation(String id, String title, String peer, int count, String lastAt, boolean group) {
    }

    private record Identity(String username, String roleName, String staffPosition) {
    }

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final String GROUP_CHAT_ID = "GROUP";
    private static final String GROUP_RECIPIENT = "GROUP";
    private static final String MANAGER_RECIPIENT = "MANAGER";
    private static final LocalNotificationServer INSTANCE = new LocalNotificationServer();
    private static final Logger LOG = Logger.getLogger(LocalNotificationServer.class.getName());

    private final AtomicLong ids = new AtomicLong();
    private final AtomicLong chatIds = new AtomicLong();
    private final AtomicLong chatRevision = new AtomicLong();
    private final List<Notification> notifications = Collections.synchronizedList(new ArrayList<>());
    private final List<ChatMessage> chatMessages = Collections.synchronizedList(new ArrayList<>());
    private volatile HttpServer server;
    private volatile int port = 8090;
    private volatile Identity identity = new Identity("", "", "");

    private LocalNotificationServer() {
    }

    public static LocalNotificationServer getInstance() {
        return INSTANCE;
    }

    public synchronized void start() {
        if (server != null) {
            return;
        }
        int basePort = parsePort(EnvReader.get("notification.port", "8090"));
        int scanCount = parsePort(EnvReader.get("notification.port.scan.count", "12"));
        scanCount = Math.max(1, Math.min(scanCount, 50));
        for (int i = 0; i < scanCount; i++) {
            int candidate = basePort + i;
            try {
                HttpServer http = HttpServer.create(new InetSocketAddress("0.0.0.0", candidate), 0);
                http.createContext("/api/notifications", this::handleNotifications);
                http.createContext("/api/chat", this::handleChat);
                http.createContext("/api/identity", this::handleIdentity);
                http.setExecutor(Executors.newCachedThreadPool(r -> {
                    Thread t = new Thread(r, "levitim-notification-server");
                    t.setDaemon(true);
                    return t;
                }));
                http.start();
                port = candidate;
                server = http;
                LOG.info(() -> "[Notification] Listening at " + localUrl());
                return;
            } catch (IOException ex) {
                if (i == scanCount - 1) {
                    System.err.println("[Notification] Could not start from port " + basePort
                            + " to " + candidate + ": " + ex.getMessage());
                }
            }
        }
    }

    public synchronized void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
    }

    public String localUrl() {
        return "http://" + resolveLanAddress() + ":" + port + "/api/notifications";
    }

    public String localChatUrl() {
        return "http://" + resolveLanAddress() + ":" + port + "/api/chat";
    }

    public void setIdentity(String username, String roleName, String staffPosition) {
        identity = new Identity(safe(username, ""), safe(roleName, ""), safe(staffPosition, ""));
    }

    public boolean currentIdentityIsManager() {
        return isManagerIdentity(identity);
    }

    public String groupChatId() {
        return GROUP_CHAT_ID;
    }

    public String defaultChatConversationId() {
        Identity id = identity;
        return isManagerIdentity(id) ? GROUP_CHAT_ID : managerConversationFor(id.username());
    }

    public String managerConversationFor(String username) {
        return "MANAGER|" + safe(username, "");
    }

    public Notification push(String type, String title, String message) {
        Notification n = new Notification(
                ids.incrementAndGet(),
                safe(type, "INFO"),
                safe(title, "Thông báo"),
                safe(message, ""),
                LocalDateTime.now().format(TS),
                false);
        synchronized (notifications) {
            notifications.add(0, n);
            while (notifications.size() > 80) {
                notifications.remove(notifications.size() - 1);
            }
        }
        alert(n);
        return n;
    }

    public void pushExpenseRequest(String voucherId, String staffName, String amountText, String remarks) {
        String message = "Phiếu " + safe(voucherId, "") + " - " + safe(amountText, "0đ")
                + " từ " + safe(staffName, "lễ tân")
                + (remarks == null || remarks.isBlank() ? "" : ". Nội dung: " + remarks.trim());
        if (isManagerIdentity(identity)) {
            push("EXPENSE_REQUEST", "Yêu cầu duyệt phiếu chi", message);
        }
        postToManagerHub("EXPENSE_REQUEST", "Yêu cầu duyệt phiếu chi", message);
    }

    public void pushTransferSuccess(String title, String amountText, String reference) {
        push("TRANSFER_SUCCESS", title, safe(amountText, "0đ") + " - " + safe(reference, ""));
    }

    public ChatMessage sendChat(String sender, String message) {
        return sendGroupChat(sender, message);
    }

    public ChatMessage sendGroupChat(String sender, String message) {
        ChatMessage msg = addChat(sender, GROUP_RECIPIENT, GROUP_CHAT_ID, message, true, true);
        postToChatPeers(sender, GROUP_RECIPIENT, GROUP_CHAT_ID, message);
        return msg;
    }

    public ChatMessage sendDirectChat(String sender, String recipient, String message) {
        String cleanSender = safe(sender, currentUsername());
        String cleanRecipient = safe(recipient, MANAGER_RECIPIENT);
        String conversationId = directConversationId(cleanSender, cleanRecipient);
        ChatMessage msg = addChat(cleanSender, cleanRecipient, conversationId, message, true, false);
        postToChatPeers(cleanSender, cleanRecipient, conversationId, message);
        return msg;
    }

    public List<ChatMessage> latestChat(String conversationId) {
        String target = safe(conversationId, defaultChatConversationId());
        synchronized (chatMessages) {
            return chatMessages.stream()
                    .filter(m -> target.equals(m.conversationId()))
                    .toList();
        }
    }

    public List<ChatMessage> latestChat() {
        return latestChat(defaultChatConversationId());
    }

    public long chatRevision() {
        return chatRevision.get();
    }

    public List<ChatConversation> chatConversations() {
        Identity id = identity;
        boolean manager = isManagerIdentity(id);
        Map<String, ChatConversation> conversations = new HashMap<>();
        conversations.put(GROUP_CHAT_ID, new ChatConversation(GROUP_CHAT_ID, "Thông báo chung", GROUP_RECIPIENT, 0, "", true));
        if (!manager) {
            String ownConversation = managerConversationFor(id.username());
            conversations.put(ownConversation, new ChatConversation(ownConversation, "Quản lý", MANAGER_RECIPIENT, 0, "", false));
        }
        synchronized (chatMessages) {
            for (ChatMessage msg : chatMessages) {
                String convId = safe(msg.conversationId(), GROUP_CHAT_ID);
                ChatConversation current = conversations.get(convId);
                String title = conversationTitle(msg, manager);
                String peer = conversationPeer(msg, manager);
                int nextCount = current == null ? 1 : current.count() + 1;
                conversations.put(convId, new ChatConversation(convId, title, peer, nextCount, msg.createdAt(), msg.group()));
            }
        }
        return conversations.values().stream()
                .sorted(Comparator
                        .comparing(LocalNotificationServer.ChatConversation::group).reversed()
                        .thenComparing((ChatConversation c) -> safe(c.lastAt(), ""), Comparator.reverseOrder())
                        .thenComparing(ChatConversation::title))
                .toList();
    }

    public List<Notification> latest() {
        synchronized (notifications) {
            return List.copyOf(notifications);
        }
    }

    public long unreadCount() {
        synchronized (notifications) {
            return notifications.stream().filter(n -> !n.read()).count();
        }
    }

    public void markAllRead() {
        synchronized (notifications) {
            List<Notification> copy = new ArrayList<>(notifications.size());
            for (Notification n : notifications) {
                copy.add(new Notification(n.id(), n.type(), n.title(), n.message(), n.createdAt(), true));
            }
            notifications.clear();
            notifications.addAll(copy);
        }
    }

    private void handleNotifications(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        if ("GET".equalsIgnoreCase(method)) {
            send(exchange, 200, "application/json; charset=utf-8", toJson().getBytes(StandardCharsets.UTF_8));
            return;
        }
        if ("POST".equalsIgnoreCase(method)) {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            push(jsonValue(body, "type"), jsonValue(body, "title"), jsonValue(body, "message"));
            send(exchange, 200, "application/json; charset=utf-8", "{\"ok\":true}".getBytes(StandardCharsets.UTF_8));
            return;
        }
        send(exchange, 405, "text/plain; charset=utf-8", "Method Not Allowed".getBytes(StandardCharsets.UTF_8));
    }

    private void handleChat(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        if ("GET".equalsIgnoreCase(method)) {
            send(exchange, 200, "application/json; charset=utf-8", chatToJson().getBytes(StandardCharsets.UTF_8));
            return;
        }
        if ("POST".equalsIgnoreCase(method)) {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String sender = jsonValue(body, "sender");
            String recipient = jsonValue(body, "recipient");
            String conversationId = jsonValue(body, "conversationId");
            String message = jsonValue(body, "message");
            boolean group = GROUP_CHAT_ID.equalsIgnoreCase(conversationId) || GROUP_RECIPIENT.equalsIgnoreCase(recipient);
            if (conversationId == null || conversationId.isBlank()) {
                conversationId = legacyConversationId(sender, recipient);
                group = GROUP_CHAT_ID.equals(conversationId);
            }
            if (shouldAcceptChat(sender, recipient, conversationId, group)) {
                addChat(sender, recipient, conversationId, message, false, group);
                push("CHAT_MESSAGE", "Tin nhắn mới", safe(sender, "Đối tác") + ": " + safe(message, ""));
            }
            send(exchange, 200, "application/json; charset=utf-8", "{\"ok\":true}".getBytes(StandardCharsets.UTF_8));
            return;
        }
        send(exchange, 405, "text/plain; charset=utf-8", "Method Not Allowed".getBytes(StandardCharsets.UTF_8));
    }

    private void handleIdentity(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            send(exchange, 405, "text/plain; charset=utf-8", "Method Not Allowed".getBytes(StandardCharsets.UTF_8));
            return;
        }
        Identity id = identity;
        String payload = "{\"username\":\"" + json(id.username())
                + "\",\"roleName\":\"" + json(id.roleName())
                + "\",\"staffPosition\":\"" + json(id.staffPosition())
                + "\",\"manager\":" + isManagerIdentity(id) + "}";
        send(exchange, 200, "application/json; charset=utf-8", payload.getBytes(StandardCharsets.UTF_8));
    }

    private String toJson() {
        StringBuilder sb = new StringBuilder("{\"unread\":").append(unreadCount()).append(",\"items\":[");
        List<Notification> list = latest();
        for (int i = 0; i < list.size(); i++) {
            Notification n = list.get(i);
            if (i > 0) {
                sb.append(',');
            }
            sb.append("{\"id\":").append(n.id())
                    .append(",\"type\":\"").append(json(n.type())).append('"')
                    .append(",\"title\":\"").append(json(n.title())).append('"')
                    .append(",\"message\":\"").append(json(n.message())).append('"')
                    .append(",\"createdAt\":\"").append(json(n.createdAt())).append('"')
                    .append(",\"read\":").append(n.read())
                    .append('}');
        }
        return sb.append("]}").toString();
    }

    private String chatToJson() {
        StringBuilder sb = new StringBuilder("{\"items\":[");
        List<ChatMessage> list = latestChat();
        for (int i = 0; i < list.size(); i++) {
            ChatMessage m = list.get(i);
            if (i > 0) {
                sb.append(',');
            }
            sb.append("{\"id\":").append(m.id())
                    .append(",\"sender\":\"").append(json(m.sender())).append('"')
                    .append(",\"recipient\":\"").append(json(m.recipient())).append('"')
                    .append(",\"conversationId\":\"").append(json(m.conversationId())).append('"')
                    .append(",\"message\":\"").append(json(m.message())).append('"')
                    .append(",\"createdAt\":\"").append(json(m.createdAt())).append('"')
                    .append(",\"mine\":").append(m.mine())
                    .append(",\"group\":").append(m.group())
                    .append('}');
        }
        return sb.append("]}").toString();
    }

    private ChatMessage addChat(String sender, String recipient, String conversationId, String message, boolean mine, boolean group) {
        ChatMessage msg = new ChatMessage(
                chatIds.incrementAndGet(),
                safe(sender, mine ? "Tôi" : "Đối tác"),
                safe(recipient, group ? GROUP_RECIPIENT : MANAGER_RECIPIENT),
                safe(conversationId, group ? GROUP_CHAT_ID : directConversationId(sender, recipient)),
                safe(message, ""),
                LocalDateTime.now().format(TS),
                mine,
                group);
        synchronized (chatMessages) {
            chatMessages.add(msg);
            while (chatMessages.size() > 120) {
                chatMessages.remove(0);
            }
        }
        chatRevision.incrementAndGet();
        return msg;
    }

    private void postToManagerHub(String type, String title, String message) {
        String target = EnvReader.get("manager.notification.url", "").trim();
        if (target.isBlank()) {
            target = localhostManagerNotificationUrls();
        }
        if (target.isBlank()) {
            return;
        }
        String[] targets = target.split(",");
        for (String raw : targets) {
            String oneTarget = raw.trim();
            if (oneTarget.isBlank()) {
                continue;
            }
            if (!isManagerNotificationTarget(oneTarget)) {
                System.err.println("[Notification] Skip non-manager notification target: " + oneTarget);
                continue;
            }
            Thread t = new Thread(() -> {
                postJson(oneTarget, "{\"type\":\"" + json(type) + "\",\"title\":\"" + json(title)
                        + "\",\"message\":\"" + json(message) + "\"}", "[Notification] Cannot post to manager hub");
            }, "levitim-notification-post");
            t.setDaemon(true);
            t.start();
        }
    }

    private void postJson(String target, String payload, String errorPrefix) {
        try {
            URL url = URI.create(target).toURL();
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(2500);
            conn.setReadTimeout(2500);
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setDoOutput(true);
            conn.getOutputStream().write(payload.getBytes(StandardCharsets.UTF_8));
            conn.getResponseCode();
            conn.disconnect();
        } catch (Exception ex) {
            System.err.println(errorPrefix + " " + target + ": " + ex.getMessage());
        }
    }

    private String localhostManagerNotificationUrls() {
        int basePort = parsePort(EnvReader.get("notification.port", "8090"));
        int scanCount = parsePort(EnvReader.get("notification.port.scan.count", "12"));
        scanCount = Math.max(1, Math.min(scanCount, 50));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < scanCount; i++) {
            int candidate = basePort + i;
            if (candidate == port) {
                continue;
            }
            if (!isLocalManagerPort(candidate)) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append("http://127.0.0.1:").append(candidate).append("/api/notifications");
        }
        return sb.toString();
    }

    private boolean isManagerNotificationTarget(String notificationUrl) {
        String identityUrl = notificationUrl;
        if (identityUrl.endsWith("/api/notifications")) {
            identityUrl = identityUrl.substring(0, identityUrl.length() - "/api/notifications".length()) + "/api/identity";
        }
        try {
            URL url = URI.create(identityUrl).toURL();
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(500);
            conn.setReadTimeout(500);
            conn.setRequestMethod("GET");
            if (conn.getResponseCode() < 200 || conn.getResponseCode() >= 300) {
                conn.disconnect();
                return false;
            }
            String body = new String(conn.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            conn.disconnect();
            return body.contains("\"manager\":true");
        } catch (Exception ex) {
            return false;
        }
    }

    private boolean isLocalManagerPort(int candidate) {
        try {
            URL url = URI.create("http://127.0.0.1:" + candidate + "/api/identity").toURL();
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(250);
            conn.setReadTimeout(250);
            conn.setRequestMethod("GET");
            if (conn.getResponseCode() < 200 || conn.getResponseCode() >= 300) {
                conn.disconnect();
                return false;
            }
            String body = new String(conn.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            conn.disconnect();
            return body.contains("\"manager\":true");
        } catch (Exception ignored) {
            return false;
        }
    }

    private static boolean isManagerIdentity(Identity id) {
        if (id == null) {
            return false;
        }
        String role = safe(id.roleName(), "").toLowerCase();
        String position = safe(id.staffPosition(), "").toLowerCase();
        return role.contains("admin")
                || role.contains("manager")
                || position.contains("manager")
                || position.contains("quản lý")
                || position.contains("quan ly");
    }

    private void postToChatPeers(String sender, String recipient, String conversationId, String message) {
        String configured = EnvReader.get("chat.peer.urls", "").trim();
        if (configured.isBlank()) {
            String managerNotificationUrl = EnvReader.get("manager.notification.url", "").trim();
            if (managerNotificationUrl.endsWith("/api/notifications")) {
                configured = managerNotificationUrl.substring(0, managerNotificationUrl.length() - "/api/notifications".length()) + "/api/chat";
            }
        }
        if (configured.isBlank()) {
            configured = localhostPeerUrls();
        }
        if (configured.isBlank()) {
            return;
        }
        String[] targets = configured.split(",");
        for (String raw : targets) {
            String target = raw.trim();
            if (target.isBlank()) {
                continue;
            }
            Thread t = new Thread(() -> {
                try {
                    URL url = URI.create(target).toURL();
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setConnectTimeout(2500);
                    conn.setReadTimeout(2500);
                    conn.setRequestMethod("POST");
                    conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                    conn.setDoOutput(true);
                    String payload = "{\"sender\":\"" + json(sender)
                            + "\",\"recipient\":\"" + json(recipient)
                            + "\",\"conversationId\":\"" + json(conversationId)
                            + "\",\"message\":\"" + json(message) + "\"}";
                    conn.getOutputStream().write(payload.getBytes(StandardCharsets.UTF_8));
                    conn.getResponseCode();
                    conn.disconnect();
                } catch (Exception ex) {
                    System.err.println("[Chat] Cannot post to peer " + target + ": " + ex.getMessage());
                }
            }, "levitim-chat-post");
            t.setDaemon(true);
            t.start();
        }
    }

    private String currentUsername() {
        return safe(identity.username(), "LeViTiM");
    }

    private String directConversationId(String sender, String recipient) {
        String cleanSender = safe(sender, currentUsername());
        String cleanRecipient = safe(recipient, MANAGER_RECIPIENT);
        if (MANAGER_RECIPIENT.equalsIgnoreCase(cleanRecipient)) {
            return managerConversationFor(cleanSender);
        }
        if (isManagerIdentity(identity)) {
            return managerConversationFor(cleanRecipient);
        }
        if (MANAGER_RECIPIENT.equalsIgnoreCase(cleanSender)) {
            return managerConversationFor(cleanRecipient);
        }
        return cleanSender.compareToIgnoreCase(cleanRecipient) <= 0
                ? cleanSender + "|" + cleanRecipient
                : cleanRecipient + "|" + cleanSender;
    }

    private String legacyConversationId(String sender, String recipient) {
        if (recipient == null || recipient.isBlank()) {
            return isManagerIdentity(identity) ? managerConversationFor(sender) : GROUP_CHAT_ID;
        }
        if (GROUP_RECIPIENT.equalsIgnoreCase(recipient)) {
            return GROUP_CHAT_ID;
        }
        return directConversationId(sender, recipient);
    }

    private boolean shouldAcceptChat(String sender, String recipient, String conversationId, boolean group) {
        if (safe(sender, "").equalsIgnoreCase(currentUsername())) {
            return false;
        }
        if (group || GROUP_CHAT_ID.equalsIgnoreCase(conversationId) || GROUP_RECIPIENT.equalsIgnoreCase(recipient)) {
            return true;
        }
        if (MANAGER_RECIPIENT.equalsIgnoreCase(recipient)) {
            return isManagerIdentity(identity);
        }
        return safe(recipient, "").equalsIgnoreCase(currentUsername());
    }

    private String conversationTitle(ChatMessage msg, boolean manager) {
        if (msg == null || msg.group()) {
            return "Thông báo chung";
        }
        if (manager) {
            return safe(msg.mine() ? msg.recipient() : msg.sender(), "Lễ tân");
        }
        return "Quản lý";
    }

    private String conversationPeer(ChatMessage msg, boolean manager) {
        if (msg == null || msg.group()) {
            return GROUP_RECIPIENT;
        }
        return manager ? safe(msg.mine() ? msg.recipient() : msg.sender(), "") : MANAGER_RECIPIENT;
    }

    private String localhostPeerUrls() {
        int basePort = parsePort(EnvReader.get("notification.port", "8090"));
        int scanCount = parsePort(EnvReader.get("notification.port.scan.count", "12"));
        scanCount = Math.max(1, Math.min(scanCount, 50));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < scanCount; i++) {
            int candidate = basePort + i;
            if (candidate == port) {
                continue;
            }
            if (!isLocalChatPortAlive(candidate)) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append(',');
            }
            sb.append("http://127.0.0.1:").append(candidate).append("/api/chat");
        }
        return sb.toString();
    }

    private boolean isLocalChatPortAlive(int candidate) {
        try {
            URL url = URI.create("http://127.0.0.1:" + candidate + "/api/chat").toURL();
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(250);
            conn.setReadTimeout(250);
            conn.setRequestMethod("GET");
            int code = conn.getResponseCode();
            conn.disconnect();
            return code >= 200 && code < 300;
        } catch (Exception ignored) {
            return false;
        }
    }

    private void alert(Notification n) {
        Thread t = new Thread(() -> {
            try {
                Toolkit.getDefaultToolkit().beep();
                if ("true".equalsIgnoreCase(EnvReader.get("notification.voice.enabled", "false"))) {
                    speak(n.title() + ". " + n.message());
                }
            } catch (Exception ignored) {
                // non-fatal desktop notification
            }
        }, "levitim-notification-alert");
        t.setDaemon(true);
        t.start();
    }

    private void speak(String text) throws IOException {
        String escaped = text.replace("'", "''");
        new ProcessBuilder("powershell", "-NoProfile", "-Command",
                "Add-Type -AssemblyName System.Speech; "
                        + "$s=New-Object System.Speech.Synthesis.SpeechSynthesizer; "
                        + "$s.Rate=0; $s.Speak('" + escaped + "');")
                .redirectErrorStream(true)
                .start();
    }

    private static void send(HttpExchange exchange, int code, String contentType, byte[] bytes) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static String jsonValue(String body, String key) {
        String marker = "\"" + key + "\"";
        int p = body.indexOf(marker);
        if (p < 0) {
            return "";
        }
        int colon = body.indexOf(':', p + marker.length());
        int start = body.indexOf('"', colon + 1);
        int end = start < 0 ? -1 : body.indexOf('"', start + 1);
        if (start < 0 || end < 0) {
            return "";
        }
        return body.substring(start + 1, end)
                .replace("\\\"", "\"")
                .replace("\\n", "\n")
                .replace("\\\\", "\\");
    }

    private static String json(String value) {
        return safe(value, "").replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }

    private static String safe(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private static int parsePort(String value) {
        try {
            int p = Integer.parseInt(value.trim());
            return p > 0 && p < 65536 ? p : 8090;
        } catch (Exception ignored) {
            return 8090;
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
                    InetAddress addr = addresses.nextElement();
                    String host = addr.getHostAddress();
                    if (host != null && host.indexOf(':') < 0 && !host.startsWith("127.")) {
                        return host;
                    }
                }
            }
        } catch (Exception ignored) {
            // fallback below
        }
        return "127.0.0.1";
    }
}
