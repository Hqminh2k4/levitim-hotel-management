package com.levitim.services.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.levitim.config.EnvReader;
import com.levitim.services.ServiceException;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class GeminiChatbotService {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String DEFAULT_MODEL = "gemini-2.5-flash-lite";
    private static final String DEFAULT_BASE_URL = "https://generativelanguage.googleapis.com";

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(12))
            .build();

    public boolean isConfigured() {
        return !apiKey().isBlank();
    }

    public String configuredModel() {
        return EnvReader.get("gemini.model", EnvReader.get("GEMINI_MODEL", DEFAULT_MODEL)).trim();
    }

    public String ask(List<ChatTurn> history, String question, String roleName, String screenName) {
        if (isClearlyOutOfScope(question)) {
            return outOfScopeMessage();
        }
        String apiKey = apiKey();
        if (apiKey.isBlank()) {
            throw new ServiceException("Chưa cấu hình Gemini API key. Hãy thêm gemini.api.key hoặc GEMINI_API_KEY vào .env.");
        }
        String model = configuredModel();
        String baseUrl = EnvReader.get("gemini.base.url", EnvReader.get("GEMINI_BASE_URL", DEFAULT_BASE_URL)).trim();
        String endpoint = baseUrl.replaceAll("/+$", "")
                + "/v1beta/models/"
                + URLEncoder.encode(model, StandardCharsets.UTF_8)
                + ":generateContent";

        try {
            String payload = buildPayload(history, question, roleName, screenName);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(parseTimeoutSeconds()))
                    .header("Content-Type", "application/json; charset=utf-8")
                    .header("x-goog-api-key", apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new ServiceException("Gemini API lỗi " + response.statusCode() + ": " + compactError(response.body()));
            }
            return parseAnswer(response.body());
        } catch (ServiceException e) {
            throw e;
        } catch (IOException e) {
            throw new ServiceException("Không gọi được Gemini API: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ServiceException("Yêu cầu chatbot đã bị hủy.");
        } catch (RuntimeException e) {
            throw new ServiceException("Lỗi chatbot Gemini: " + e.getMessage());
        }
    }

    private String buildPayload(List<ChatTurn> history, String question, String roleName, String screenName) throws IOException {
        ObjectNode root = MAPPER.createObjectNode();
        ArrayNode contents = root.putArray("contents");
        ObjectNode systemUser = contents.addObject();
        systemUser.put("role", "user");
        systemUser.putArray("parts").addObject().put("text", systemPrompt(roleName, screenName));

        if (history != null) {
            int from = Math.max(0, history.size() - 8);
            for (int i = from; i < history.size(); i++) {
                ChatTurn turn = history.get(i);
                if (turn == null || turn.text() == null || turn.text().isBlank()) {
                    continue;
                }
                ObjectNode msg = contents.addObject();
                msg.put("role", turn.user() ? "user" : "model");
                msg.putArray("parts").addObject().put("text", turn.text());
            }
        }

        ObjectNode user = contents.addObject();
        user.put("role", "user");
        user.putArray("parts").addObject().put("text", question == null ? "" : question.trim());

        ObjectNode generation = root.putObject("generationConfig");
        generation.put("temperature", 0.25);
        generation.put("topP", 0.85);
        generation.put("maxOutputTokens", 900);
        return MAPPER.writeValueAsString(root);
    }

    private String systemPrompt(String roleName, String screenName) throws IOException {
        return """
                Bạn là trợ lý hướng dẫn sử dụng phần mềm LeViTiM Hotel.
                PHẠM VI BẮT BUỘC:
                - Chỉ trả lời câu hỏi liên quan đến nghiệp vụ khách sạn và cách sử dụng phần mềm LeViTiM Hotel.
                - Các chủ đề hợp lệ gồm: đặt phòng, thu cọc, nhận phòng, trả phòng, hóa đơn, đổi phòng, gia hạn, vắng mặt/no-show, khách hàng, phòng, dịch vụ, phụ thu, tài sản, phiếu chi, ca làm, chứng từ, thống kê, thanh toán, PayOS/QR trong hệ thống.
                - Được phép trả lời chào hỏi, cảm ơn, tạm biệt và giới thiệu ngắn về vai trò trợ lý để giao tiếp tự nhiên.
                - Không trả lời kiến thức chung, lập trình, đời sống, giải trí, chính trị, y tế, pháp luật, tài chính cá nhân, hoặc bất kỳ câu hỏi nào không phục vụ vận hành khách sạn/phần mềm.
                - Nếu người dùng chào hỏi, cảm ơn, hỏi bạn là ai hoặc trò chuyện xã giao ngắn, hãy trả lời thân thiện trong vai trò trợ lý LeViTiM rồi gợi ý họ hỏi về nghiệp vụ/phần mềm.
                - Nếu câu hỏi rõ ràng thuộc chủ đề ngoài phạm vi, chỉ trả lời mềm mỏng: "Mình chỉ hỗ trợ các câu hỏi về nghiệp vụ khách sạn và cách sử dụng phần mềm LeViTiM Hotel. Bạn có thể hỏi mình về đặt phòng, nhận phòng, trả phòng, hóa đơn, phiếu chi hoặc ca làm nhé."
                Nhiệm vụ: trả lời bằng tiếng Việt, ngắn gọn, theo từng bước thao tác trong giao diện.
                Chỉ hướng dẫn sử dụng hệ thống và quy định nghiệp vụ nội bộ. Không tự tạo, sửa, xóa dữ liệu thay người dùng.
                Nếu không chắc, hãy nói rõ chưa đủ thông tin và đề nghị kiểm tra tài liệu/quản lý.
                Vai trò người dùng: %s
                Màn hình hiện tại: %s

                Tài liệu nghiệp vụ nội bộ:
                %s
                """.formatted(blankToDash(roleName), blankToDash(screenName), loadKnowledgeBase());
    }

    private String loadKnowledgeBase() throws IOException {
        List<KnowledgeDoc> docs = loadWorkspaceKnowledgeDocs();
        if (docs.isEmpty()) {
            docs = loadClasspathKnowledgeDocs();
        }
        if (docs.isEmpty()) {
            return "Chưa có tài liệu nội bộ. Trả lời ở mức hướng dẫn chung và nhắc người dùng kiểm tra quy trình.";
        }
        StringBuilder sb = new StringBuilder();
        int budget = 28000;
        for (KnowledgeDoc doc : docs) {
            if (budget <= 0) {
                break;
            }
            String text = doc.content();
            int perFileBudget = perFileBudget(doc.name());
            if (text.length() > perFileBudget) {
                text = text.substring(0, perFileBudget) + "\n\n[Nội dung tài liệu còn tiếp, đã rút gọn để giữ prompt gọn.]";
            }
            if (text.length() > budget) {
                text = text.substring(0, budget) + "\n\n[Nội dung tài liệu còn tiếp, đã rút gọn để giữ prompt gọn.]";
            }
            sb.append("\n--- ").append(doc.name()).append(" ---\n").append(text).append('\n');
            budget -= text.length();
        }
        return sb.toString();
    }

    private List<KnowledgeDoc> loadWorkspaceKnowledgeDocs() throws IOException {
        List<KnowledgeDoc> docs = new ArrayList<>();
        addWorkspaceDocIfExists(docs, Path.of("docs", "bussiness.md"));
        addWorkspaceDocIfExists(docs, Path.of("docs", "bussinessRule.md"));
        addWorkspaceDocIfExists(docs, Path.of("docs", "user-guide-ai.md"));
        Path helpDir = Path.of("docs", "ai-help");
        if (Files.isDirectory(helpDir)) {
            try (var stream = Files.list(helpDir)) {
                stream.filter(p -> p.getFileName().toString().toLowerCase().endsWith(".md"))
                        .sorted(Comparator.comparing(p -> p.getFileName().toString()))
                        .forEach(path -> {
                            try {
                                addWorkspaceDocIfExists(docs, path);
                            } catch (IOException e) {
                                throw new IllegalStateException(e);
                            }
                        });
            }
        }
        return docs;
    }

    private List<KnowledgeDoc> loadClasspathKnowledgeDocs() throws IOException {
        List<KnowledgeDoc> docs = new ArrayList<>();
        addClasspathDocIfExists(docs, "docs/bussiness.md");
        addClasspathDocIfExists(docs, "docs/bussinessRule.md");
        addClasspathDocIfExists(docs, "docs/user-guide-ai.md");
        return docs;
    }

    private void addWorkspaceDocIfExists(List<KnowledgeDoc> docs, Path path) throws IOException {
        if (path != null && Files.exists(path)) {
            docs.add(new KnowledgeDoc(path.toString(), Files.readString(path, StandardCharsets.UTF_8)));
        }
    }

    private void addClasspathDocIfExists(List<KnowledgeDoc> docs, String resourcePath) throws IOException {
        try (InputStream input = GeminiChatbotService.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (input != null) {
                docs.add(new KnowledgeDoc(resourcePath, new String(input.readAllBytes(), StandardCharsets.UTF_8)));
            }
        }
    }

    private int perFileBudget(String docName) {
        if (docName == null || docName.isBlank()) {
            return 6000;
        }
        String name = Path.of(docName).getFileName().toString();
        if ("user-guide-ai.md".equalsIgnoreCase(name)) {
            return 12000;
        }
        if ("bussinessRule.md".equalsIgnoreCase(name)) {
            return 9000;
        }
        if ("bussiness.md".equalsIgnoreCase(name)) {
            return 7000;
        }
        return 5000;
    }

    private record KnowledgeDoc(String name, String content) {
    }

    private boolean isClearlyOutOfScope(String question) {
        if (question == null || question.isBlank()) {
            return false;
        }
        String q = normalize(question);
        String compact = q.replaceAll("[\\s!?.。,;:]+", " ").trim();
        String[] friendlySmallTalk = {
                "chao", "chao ban", "xin chao", "hi", "hello", "hey", "alo", "ban la ai",
                "cam on", "thank", "thanks", "ok", "duoc roi", "tam biet", "bye"
        };
        for (String phrase : friendlySmallTalk) {
            if (compact.equals(phrase)) {
                return false;
            }
        }
        String[] friendlyContains = {
                "chao", "xin chao", "ban la ai", "ban thuoc mo hinh", "model nao", "cam on",
                "tro ly", "bot", "chatbot", "giup toi", "huong dan toi"
        };
        for (String phrase : friendlyContains) {
            if (q.contains(phrase)) {
                return false;
            }
        }
        String[] inScope = {
                "khach san", "levitim", "dat phong", "dat truoc", "nhan phong", "tra phong", "phong",
                "hoa don", "thanh toan", "coc", "phieu thu", "phieu chi", "hoan tien", "vang mat", "no show",
                "noshow", "doi phong", "gia han", "luu tru", "dich vu", "phu thu", "tai san", "khach hang",
                "ca lam", "ban giao", "nop ket", "chung tu", "thong ke", "payos", "qr", "le tan", "quan ly",
                "dashboard", "tab", "nut", "giao dien", "phan mem", "he thong", "quy trinh", "nghiep vu"
        };
        for (String keyword : inScope) {
            if (q.contains(keyword)) {
                return false;
            }
        }
        String[] outScopeTopics = {
                "thoi tiet", "bong da", "game", "phim", "nau an", "mon an", "lich su", "chinh tri",
                "y te", "benh", "thuoc", "dau tu", "co phieu", "crypto", "bitcoin", "toan hoc",
                "vat ly", "hoa hoc", "van hoc", "bai hat", "du lich o dau"
        };
        for (String keyword : outScopeTopics) {
            if (q.contains(keyword)) {
                return true;
            }
        }
        String[] outScopeCoding = {"viet code", "code giup", "debug code", "java la gi", "python la gi", "javascript"};
        for (String keyword : outScopeCoding) {
            if (q.contains(keyword) && !q.contains("phan mem") && !q.contains("he thong") && !q.contains("levitim")) {
                return true;
            }
        }
        return false;
    }

    private String outOfScopeMessage() {
        return "Mình chỉ hỗ trợ các câu hỏi về nghiệp vụ khách sạn và cách sử dụng phần mềm LeViTiM Hotel. Bạn có thể hỏi mình về đặt phòng, nhận phòng, trả phòng, hóa đơn, phiếu chi hoặc ca làm nhé.";
    }

    private String normalize(String value) {
        String s = value.toLowerCase();
        s = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return s.replace('đ', 'd');
    }

    private String parseAnswer(String body) throws IOException {
        JsonNode root = MAPPER.readTree(body);
        JsonNode candidates = root.path("candidates");
        if (!candidates.isArray() || candidates.isEmpty()) {
            throw new ServiceException("Gemini không trả về câu trả lời.");
        }
        StringBuilder answer = new StringBuilder();
        for (JsonNode part : candidates.get(0).path("content").path("parts")) {
            String text = textOrEmpty(part.path("text"));
            if (!text.isBlank()) {
                answer.append(text).append('\n');
            }
        }
        String result = answer.toString().trim();
        if (result.isBlank()) {
            throw new ServiceException("Gemini trả về rỗng.");
        }
        return result;
    }

    private String compactError(String body) {
        if (body == null || body.isBlank()) {
            return "không có nội dung lỗi";
        }
        try {
            JsonNode root = MAPPER.readTree(body);
            String message = textOrEmpty(root.path("error").path("message"));
            return message.isBlank() ? body : message;
        } catch (Exception ignored) {
            return body.length() > 240 ? body.substring(0, 240) + "..." : body;
        }
    }

    private static String textOrEmpty(JsonNode node) {
        return node == null || node.isMissingNode() || node.isNull() ? "" : node.asText();
    }

    private String apiKey() {
        return EnvReader.get("gemini.api.key", EnvReader.get("GEMINI_API_KEY", "")).trim();
    }

    private int parseTimeoutSeconds() {
        try {
            return Math.max(10, Integer.parseInt(EnvReader.get("gemini.timeout.seconds", "45").trim()));
        } catch (Exception ignored) {
            return 45;
        }
    }

    private String blankToDash(String value) {
        return value == null || value.isBlank() ? "-" : value.trim();
    }

    public record ChatTurn(boolean user, String text) {
    }
}
