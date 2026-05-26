package com.levitim.controller.chatbot;

import java.util.ArrayList;
import java.util.List;

import com.levitim.entities.UserAccount;
import com.levitim.services.ServiceException;
import com.levitim.services.impl.GeminiChatbotService;
import com.levitim.utils.SessionManager;

import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

public class ChatbotController {

    @FXML
    private Label lblAiStatus;
    @FXML
    private VBox chatHistoryBox;
    @FXML
    private TextField txtQuestion;
    @FXML
    private Button btnSend;

    private final GeminiChatbotService chatbotService = new GeminiChatbotService();
    private final List<GeminiChatbotService.ChatTurn> history = new ArrayList<>();

    @FXML
    public void initialize() {
        if (lblAiStatus != null) {
            lblAiStatus.setText(chatbotService.isConfigured()
                    ? "Gemini API - " + chatbotService.configuredModel()
                    : "Chưa cấu hình Gemini API key");
        }
        addBotMessage("""
                Xin chào, tôi là trợ lý hướng dẫn sử dụng LeViTiM Hotel.
                Bạn có thể hỏi cách đặt phòng, nhận phòng, trả phòng, đổi phòng, xử lý vắng mặt hoặc phiếu chi.
                """.trim());
    }

    @FXML
    public void handleSendQuestion() {
        if (txtQuestion == null || btnSend == null) {
            return;
        }
        String question = txtQuestion.getText();
        if (question == null || question.isBlank()) {
            return;
        }
        if (!chatbotService.isConfigured()) {
            addBotMessage("Chưa cấu hình Gemini API key. Hãy thêm `gemini.api.key=...` vào file `.env` rồi mở lại ứng dụng.");
            return;
        }
        String cleanQuestion = question.trim();
        txtQuestion.clear();
        addUserMessage(cleanQuestion);
        setBusy(true);
        addBotMessage("Đang suy nghĩ...");

        Task<String> task = new Task<>() {
            @Override
            protected String call() {
                return chatbotService.ask(List.copyOf(history), cleanQuestion, currentRole(), currentScreenName());
            }
        };
        task.setOnSucceeded(e -> {
            removeThinkingMessage();
            String answer = task.getValue();
            history.add(new GeminiChatbotService.ChatTurn(true, cleanQuestion));
            history.add(new GeminiChatbotService.ChatTurn(false, answer));
            addBotMessage(answer);
            setBusy(false);
        });
        task.setOnFailed(e -> {
            removeThinkingMessage();
            Throwable ex = task.getException();
            String message = ex == null ? "Không gọi được Gemini API."
                    : ex instanceof ServiceException ? ex.getMessage()
                    : "Không gọi được Gemini API: " + ex.getMessage();
            addBotMessage(message);
            setBusy(false);
        });
        Thread t = new Thread(task, "levitim-gemini-chatbot");
        t.setDaemon(true);
        t.start();
    }

    @FXML
    public void handleQuickBooking() {
        sendQuick("Hướng dẫn tôi quy trình đặt phòng mới và thu cọc.");
    }

    @FXML
    public void handleQuickCheckout() {
        sendQuick("Hướng dẫn tôi trả phòng và thanh toán hóa đơn.");
    }

    @FXML
    public void handleQuickNoShow() {
        sendQuick("Khách không đến nhận phòng thì xử lý vắng mặt như thế nào?");
    }

    @FXML
    public void handleQuickRoomChange() {
        sendQuick("Đổi phòng sau khi nhận phòng tính tiền như thế nào?");
    }

    private void sendQuick(String text) {
        if (txtQuestion != null) {
            txtQuestion.setText(text);
        }
        handleSendQuestion();
    }

    private void addUserMessage(String text) {
        addMessage(text, true);
    }

    private void addBotMessage(String text) {
        addMessage(text, false);
    }

    private void addMessage(String text, boolean user) {
        VBox historyBox = chatHistoryBox;
        if (historyBox == null) {
            return;
        }
        StackPane bubble = new StackPane(user ? plainTextLabel(text) : markdownText(text));
        bubble.getStyleClass().add(user ? "ai-chat-bubble-user" : "ai-chat-bubble-bot");
        bubble.setMaxWidth(950);
        HBox row = new HBox(bubble);
        row.setAlignment(user ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        historyBox.getChildren().add(row);
        Platform.runLater(historyBox::requestLayout);
    }

    private Label plainTextLabel(String text) {
        Label label = new Label(text == null ? "" : text.trim());
        label.setWrapText(true);
        label.setMaxWidth(900);
        return label;
    }

    private VBox markdownText(String raw) {
        VBox box = new VBox(6);
        box.setMaxWidth(900);
        String text = raw == null ? "" : raw.trim();
        String[] lines = text.split("\\R");
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isBlank()) {
                box.getChildren().add(spacer(4));
                continue;
            }
            Label block = new Label();
            block.setWrapText(true);
            block.setMaxWidth(900);
            if (trimmed.startsWith("### ")) {
                block.setText(stripMarkdown(trimmed.substring(4)).trim());
                block.getStyleClass().add("ai-md-heading");
                box.getChildren().add(block);
            } else if (trimmed.startsWith("## ")) {
                block.setText(stripMarkdown(trimmed.substring(3)).trim());
                block.getStyleClass().add("ai-md-heading");
                box.getChildren().add(block);
            } else if (trimmed.startsWith("# ")) {
                block.setText(stripMarkdown(trimmed.substring(2)).trim());
                block.getStyleClass().add("ai-md-heading");
                box.getChildren().add(block);
            } else if (trimmed.matches("^\\d+\\.\\s+.*")) {
                box.getChildren().add(inlineMarkdown(trimmed, "ai-md-line"));
            } else if (trimmed.startsWith("- ") || trimmed.startsWith("* ")) {
                box.getChildren().add(inlineMarkdown("• " + trimmed.substring(2), "ai-md-line"));
            } else {
                box.getChildren().add(inlineMarkdown(trimmed, "ai-md-line"));
            }
        }
        return box;
    }

    private TextFlow inlineMarkdown(String raw, String styleClass) {
        TextFlow flow = new TextFlow();
        flow.setMaxWidth(900);
        flow.getStyleClass().add(styleClass);
        String text = raw == null ? "" : raw;
        int index = 0;
        while (index < text.length()) {
            int start = text.indexOf("**", index);
            if (start < 0) {
                flow.getChildren().add(textNode(stripMarkdown(text.substring(index)), false));
                break;
            }
            if (start > index) {
                flow.getChildren().add(textNode(stripMarkdown(text.substring(index, start)), false));
            }
            int end = text.indexOf("**", start + 2);
            if (end < 0) {
                flow.getChildren().add(textNode(stripMarkdown(text.substring(start)), false));
                break;
            }
            flow.getChildren().add(textNode(stripMarkdown(text.substring(start + 2, end)), true));
            index = end + 2;
        }
        return flow;
    }

    private Text textNode(String value, boolean bold) {
        Text t = new Text(value);
        t.getStyleClass().add(bold ? "ai-md-bold" : "ai-md-text");
        return t;
    }

    private Label spacer(double height) {
        Label spacer = new Label("");
        spacer.setMinHeight(height);
        spacer.setPrefHeight(height);
        return spacer;
    }

    private String stripMarkdown(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("**", "")
                .replace("__", "")
                .replace("`", "");
    }

    private void removeThinkingMessage() {
        if (chatHistoryBox == null || chatHistoryBox.getChildren().isEmpty()) {
            return;
        }
        int last = chatHistoryBox.getChildren().size() - 1;
        chatHistoryBox.getChildren().remove(last);
    }

    private void setBusy(boolean busy) {
        if (btnSend != null) {
            btnSend.setDisable(busy);
        }
        if (txtQuestion != null) {
            txtQuestion.setDisable(busy);
        }
    }

    private String currentRole() {
        UserAccount user = SessionManager.getInstance().getCurrentUser();
        return user == null ? "-" : user.getRoleName();
    }

    private String currentScreenName() {
        return "Chatbot";
    }
}
