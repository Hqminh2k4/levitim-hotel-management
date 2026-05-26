package com.levitim.controller.auth;

import com.levitim.app.MainApp;
import com.levitim.config.ViewRoutes;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.TextField;

/**
 * Legacy standalone forgot-password screen (stub).
 *
 * @deprecated Replaced by the unified flow in {@link LoginController} and {@code LoginView.fxml}.
 */
@Deprecated
public class ForgotPasswordController {

    @FXML
    private TextField txtEmail;

    /**
     * Simulate sending an OTP to the provided email address.
     * In production this method would call a mail service
     * (configured in .env) and persist the OTP.
     */
    @FXML
    private void handleSendOtp(ActionEvent event) {
        String email = txtEmail.getText();
        if (email == null || email.isBlank()) {
            showAlert(Alert.AlertType.WARNING, "Cảnh báo", "Vui lòng nhập thư điện tử đăng ký.");
            return;
        }

        // TODO: Integrate real OTP generation & email sending.
        // For now we just show a success message.
        showAlert(Alert.AlertType.INFORMATION, "Đã gửi mã xác nhận",
                "Mã xác nhận đã được gửi tới thư điện tử: " + email + "\nVui lòng kiểm tra hộp thư của bạn.");
    }

    /**
     * Return to the login screen.
     */
    @FXML
    private void handleBackToLogin(ActionEvent event) {
        try {
            MainApp.setRoot(ViewRoutes.LOGIN, "LeViTiM Hotel — Sign in", 1050, 700);
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Lỗi", e.getMessage());
        }
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
