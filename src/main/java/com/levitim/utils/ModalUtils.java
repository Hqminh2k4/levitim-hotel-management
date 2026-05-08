package com.levitim.utils;

import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.StageStyle;
import javafx.stage.Window;

import java.util.Objects;
import java.util.Optional;

/**
 * Modal thống nhất toàn app (không dùng Alert mặc định).
 */
public final class ModalUtils {

    private ModalUtils() {
    }

    public static void applyStylesheet(DialogPane pane) {
        var url = ModalUtils.class.getResource("/css/app.css");
        if (url != null) {
            pane.getStylesheets().add(url.toExternalForm());
        }
        if (!pane.getStyleClass().contains("app-alert-dialog")) {
            pane.getStyleClass().add("app-alert-dialog");
        }
        if (!pane.getStyleClass().contains("app-modal-luxury")) {
            pane.getStyleClass().add("app-modal-luxury");
        }
    }

    private static void applyTypeClass(DialogPane pane, String typeClass) {
        pane.getStyleClass().removeAll(
                "app-alert-info",
                "app-alert-error",
                "app-alert-warning",
                "app-alert-confirm",
                "app-alert-prompt",
                "app-alert-checkin"
        );
        if (typeClass != null && !typeClass.isBlank()) {
            pane.getStyleClass().add(typeClass);
        }
    }

    public static void showError(String title, String content) {
        showError(null, title, "Không thực hiện được", content, null);
    }

    public static void showInfo(String title, String content) {
        showInfo(null, title, null, content, null);
    }

    public static void showError(Window owner, String title, String headline, String summary, String detailLines) {
        show(owner, title, headline, summary, detailLines, "app-alert-error");
    }

    public static void showWarning(Window owner, String title, String headline, String summary, String detailLines) {
        show(owner, title, headline, summary, detailLines, "app-alert-warning");
    }

    public static void showInfo(Window owner, String title, String headline, String summary, String detailLines) {
        show(owner, title, headline, summary, detailLines, "app-alert-info");
    }

    private static void show(
            Window owner,
            String title,
            String headline,
            String summary,
            String detailLines,
            String typeClass
    ) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.initStyle(StageStyle.TRANSPARENT);
        if (owner != null) {
            dialog.initOwner(owner);
        }
        dialog.setTitle(Objects.requireNonNullElse(title, "Thông báo"));
        String decoratedHeader = decorateHeader(typeClass, headline != null ? headline : title);
        dialog.setHeaderText(decoratedHeader);
        ButtonType okType = new ButtonType("Đã hiểu", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().setAll(okType);

        VBox content = new VBox(10);
        if (summary != null && !summary.isBlank()) {
            Label summaryLabel = new Label(summary);
            summaryLabel.setWrapText(true);
            summaryLabel.getStyleClass().add("app-alert-prompt-label");
            content.getChildren().add(summaryLabel);
        }
        if (detailLines != null && !detailLines.isBlank()) {
            Label cap = new Label("Chi tiết:");
            cap.setWrapText(true);
            cap.getStyleClass().add("app-alert-detail-caption");
            TextArea ta = new TextArea(detailLines.trim());
            ta.setEditable(false);
            ta.setWrapText(true);
            long lines = detailLines.chars().filter(ch -> ch == '\n').count() + 1;
            ta.setPrefRowCount((int) Math.min(14, Math.max(4, lines)));
            ta.setMaxHeight(260);
            ta.setMaxWidth(560);
            ta.getStyleClass().add("app-alert-detail-text");
            VBox.setVgrow(ta, Priority.ALWAYS);
            content.getChildren().addAll(cap, ta);
        }
        dialog.getDialogPane().setContent(content);
        applyStylesheet(dialog.getDialogPane());
        applyTypeClass(dialog.getDialogPane(), typeClass);
        dialog.getDialogPane().setMinWidth(420);
        dialog.setOnShown(e -> styleSecondaryButtons(dialog.getDialogPane()));
        dialog.showAndWait();
    }

    public static boolean showConfirmation(String title, String content) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.setTitle(title != null ? title : "Xác nhận");
        dialog.setHeaderText("Xác nhận thao tác");
        ButtonType okType = new ButtonType("Xác nhận", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(okType, cancelType);
        Label label = new Label(content != null ? content : "");
        label.setWrapText(true);
        label.getStyleClass().add("app-alert-prompt-label");
        dialog.getDialogPane().setContent(new VBox(10, label));
        applyStylesheet(dialog.getDialogPane());
        applyTypeClass(dialog.getDialogPane(), "app-alert-confirm");
        dialog.getDialogPane().setMinWidth(400);
        dialog.setOnShown(e -> styleSecondaryButtons(dialog.getDialogPane()));
        Optional<ButtonType> result = dialog.showAndWait();
        return result.isPresent() && result.get() == okType;
    }

    private static void styleSecondaryButtons(DialogPane pane) {
        if (pane == null) {
            return;
        }
        for (ButtonType t : pane.getButtonTypes()) {
            if (t.getButtonData() == ButtonBar.ButtonData.CANCEL_CLOSE
                    || t.getButtonData() == ButtonBar.ButtonData.NO) {
                var n = pane.lookupButton(t);
                if (n instanceof Button b && !b.getStyleClass().contains("cancel-button")) {
                    b.getStyleClass().add("cancel-button");
                }
            }
        }
    }

    private static String decorateHeader(String typeClass, String baseHeader) {
        String h = (baseHeader == null || baseHeader.isBlank()) ? "Thông báo" : baseHeader.trim();
        return switch (typeClass) {
            case "app-alert-error" -> "⚠ " + h;
            case "app-alert-warning" -> "✦ " + h;
            case "app-alert-info" -> "✓ " + h;
            case "app-alert-confirm" -> "⟡ " + h;
            default -> h;
        };
    }

    public static Optional<String> promptText(Window owner,
                                              String title,
                                              String header,
                                              String promptLabel,
                                              String initialValue) {
        Dialog<String> dialog = new Dialog<>();
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.initOwner(owner);
        dialog.setTitle(title != null ? title : "Nhập liệu");
        dialog.setHeaderText(header);
        ButtonType okType = new ButtonType("Xác nhận", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelType = new ButtonType("Hủy", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(okType, cancelType);

        TextField field = new TextField(initialValue != null ? initialValue : "");
        field.getStyleClass().add("app-alert-prompt-field");

        Label pl = new Label(promptLabel);
        pl.setWrapText(true);
        pl.getStyleClass().add("app-alert-prompt-label");
        VBox form = new VBox(10, pl, field);
        dialog.getDialogPane().setContent(form);
        applyStylesheet(dialog.getDialogPane());
        applyTypeClass(dialog.getDialogPane(), "app-alert-prompt");
        dialog.getDialogPane().setMinWidth(440);
        dialog.setOnShown(e -> styleSecondaryButtons(dialog.getDialogPane()));

        dialog.setResultConverter(btn -> btn == okType ? field.getText() : null);
        Platform.runLater(field::requestFocus);

        return dialog.showAndWait()
                .map(s -> s != null ? s.trim() : "")
                .filter(s -> !s.isEmpty());
    }
}
