package com.levitim.utils;

import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import javafx.util.Duration;

import java.math.BigDecimal;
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
        dialog.setOnShown(e -> {
            styleTransparentScene(dialog.getDialogPane());
            styleSecondaryButtons(dialog.getDialogPane());
        });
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
        dialog.setOnShown(e -> {
            styleTransparentScene(dialog.getDialogPane());
            styleSecondaryButtons(dialog.getDialogPane());
        });
        Optional<ButtonType> result = dialog.showAndWait();
        return result.isPresent() && result.get() == okType;
    }

    /**
     * Dialog hỏi người dùng có muốn lưu mật khẩu khi đăng xuất không.
     * @return true = lưu mật khẩu, false = không lưu
     */
    public static boolean showSavePasswordConfirmation() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initStyle(StageStyle.TRANSPARENT);
        dialog.setTitle("Đăng xuất");
        dialog.setHeaderText("Lưu mật khẩu");
        ButtonType saveType = new ButtonType("Lưu mật khẩu", ButtonBar.ButtonData.OK_DONE);
        ButtonType dontSaveType = new ButtonType("Không lưu", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(saveType, dontSaveType);
        Label label = new Label("Bạn có muốn lưu mật khẩu cho lần đăng nhập tiếp theo không?");
        label.setWrapText(true);
        label.getStyleClass().add("app-alert-prompt-label");
        dialog.getDialogPane().setContent(new VBox(10, label));
        applyStylesheet(dialog.getDialogPane());
        applyTypeClass(dialog.getDialogPane(), "app-alert-confirm");
        dialog.getDialogPane().setMinWidth(400);
        dialog.setOnShown(e -> {
            styleTransparentScene(dialog.getDialogPane());
            styleSecondaryButtons(dialog.getDialogPane());
        });
        Optional<ButtonType> result = dialog.showAndWait();
        return result.isPresent() && result.get() == saveType;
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

    private static void styleTransparentScene(DialogPane pane) {
        if (pane != null && pane.getScene() != null) {
            pane.getScene().setFill(Color.TRANSPARENT);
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
        dialog.setOnShown(e -> {
            styleTransparentScene(dialog.getDialogPane());
            styleSecondaryButtons(dialog.getDialogPane());
        });

        dialog.setResultConverter(btn -> btn == okType ? field.getText() : null);
        Platform.runLater(field::requestFocus);

        return dialog.showAndWait()
                .map(s -> s != null ? s.trim() : "")
                .filter(s -> !s.isEmpty());
    }

    /**
     * Hiển thị thông báo thu cọc thành công với phong cách premium, glassmorphism và hiệu ứng mượt mà.
     */
    public static void showPremiumSuccessNotification(Window owner, String title, String headline, BigDecimal amount, boolean bankTransfer) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.initStyle(StageStyle.TRANSPARENT);
        if (owner != null) {
            dialog.initOwner(owner);
        }
        dialog.setTitle(title != null ? title : "Xác nhận cọc");

        ButtonType okType = new ButtonType("Đóng", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().setAll(okType);

        VBox root = new VBox(20);
        root.setAlignment(javafx.geometry.Pos.CENTER);
        root.setStyle(
            "-fx-background-color: rgba(255, 255, 255, 0.95);" +
            "-fx-background-radius: 20px;" +
            "-fx-border-color: rgba(99, 102, 241, 0.25);" +
            "-fx-border-radius: 20px;" +
            "-fx-border-width: 1.5px;" +
            "-fx-padding: 30 40 30 40;" +
            "-fx-effect: dropshadow(three-pass-box, rgba(15, 23, 42, 0.18), 30, 0, 0, 10);"
        );

        Label checkmark = new Label("✓");
        checkmark.setStyle(
            "-fx-font-size: 54px;" +
            "-fx-text-fill: #10b981;" +
            "-fx-font-weight: bold;" +
            "-fx-background-color: #ecfdf5;" +
            "-fx-background-radius: 50%;" +
            "-fx-min-width: 90px;" +
            "-fx-min-height: 90px;" +
            "-fx-alignment: center;"
        );

        Label lblHeadline = new Label(headline != null ? headline : "Thanh toán cọc thành công!");
        lblHeadline.setStyle(
            "-fx-font-size: 20px;" +
            "-fx-font-weight: 800;" +
            "-fx-text-fill: #0f172a;"
        );

        VBox amountBox = new VBox(4);
        amountBox.setAlignment(javafx.geometry.Pos.CENTER);
        amountBox.setStyle(
            "-fx-background-color: #f8fafc;" +
            "-fx-background-radius: 12px;" +
            "-fx-padding: 14 24;" +
            "-fx-min-width: 280px;"
        );

        Label lblAmountTitle = new Label("SỐ TIỀN ĐÃ THU CỌC");
        lblAmountTitle.setStyle(
            "-fx-font-size: 11px;" +
            "-fx-font-weight: 800;" +
            "-fx-text-fill: #64748b;" +
            "-fx-letter-spacing: 0.8px;"
        );

        String formattedAmount = String.format("%,dđ", amount.longValue());
        Label lblAmountValue = new Label(formattedAmount);
        lblAmountValue.setStyle(
            "-fx-font-size: 28px;" +
            "-fx-font-weight: 900;" +
            "-fx-text-fill: #4f46e5;"
        );

        amountBox.getChildren().addAll(lblAmountTitle, lblAmountValue);

        HBox infoBox = new HBox(8);
        infoBox.setAlignment(javafx.geometry.Pos.CENTER);

        Label lblMethodTitle = new Label("Phương thức:");
        lblMethodTitle.setStyle("-fx-font-size: 13px; -fx-text-fill: #64748b; -fx-font-weight: 600;");

        Label lblMethodValue = new Label(bankTransfer ? "Chuyển khoản" : "Tiền mặt");
        lblMethodValue.setStyle("-fx-font-size: 13px; -fx-text-fill: #0f172a; -fx-font-weight: bold;");

        infoBox.getChildren().addAll(lblMethodTitle, lblMethodValue);

        Button closeButton = new Button("Đóng");
        closeButton.setMinWidth(96);
        closeButton.setMinHeight(44);
        closeButton.setStyle(
            "-fx-background-color: #4f46e5;" +
            "-fx-text-fill: white;" +
            "-fx-font-weight: 800;" +
            "-fx-background-radius: 10px;" +
            "-fx-padding: 10 24;" +
            "-fx-cursor: hand;"
        );
        closeButton.setOnAction(e -> {
            dialog.setResult(null);
            dialog.close();
        });

        HBox actionRow = new HBox(closeButton);
        actionRow.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);
        actionRow.setMaxWidth(Double.MAX_VALUE);

        root.getChildren().addAll(checkmark, lblHeadline, amountBox, infoBox, actionRow);

        dialog.getDialogPane().setContent(root);
        applyStylesheet(dialog.getDialogPane());
        dialog.getDialogPane().getStyleClass().add("app-alert-prompt");

        dialog.setOnShown(e -> {
            styleTransparentScene(dialog.getDialogPane());
            Node ok = dialog.getDialogPane().lookupButton(okType);
            if (ok != null) {
                ok.setVisible(false);
                ok.setManaged(false);
            }
            if (dialog.getDialogPane().getScene() != null) {
                dialog.getDialogPane().getScene().setOnKeyPressed(keyEvent -> {
                    if (keyEvent.getCode() == javafx.scene.input.KeyCode.ESCAPE) {
                        dialog.close();
                    }
                });
            }
            closeButton.toFront();

            FadeTransition fade = new FadeTransition(Duration.millis(350), root);
            fade.setFromValue(0.0);
            fade.setToValue(1.0);

            fade.play();
        });

        dialog.showAndWait();
    }
}
